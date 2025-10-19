package com.carrental.demo.service;


import com.carrental.demo.model.Booking;
import com.carrental.demo.model.Car;
import com.carrental.demo.repo.BookingRepository;
import com.carrental.demo.repo.CarRepository;
import com.carrental.demo.repo.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class BookingService {

    private final UserRepository userRepository;

    private final BookingRepository bookingRepository;
    private final CarRepository carRepository;

    public BookingService(BookingRepository bookingRepository, CarRepository carRepository, UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.carRepository = carRepository;
        this.userRepository = userRepository;
    }

    public Booking createBooking(Long carId, Long userId, String startDateStr, String endDateStr) throws Exception {
        Optional<Car> carOpt = carRepository.findById(carId);
        if(carOpt.isEmpty()) throw new Exception("Car not found");

        Car car = carOpt.get();
        if(!car.getAvailable()) throw new Exception("Car is not available");

        LocalDate startDate = LocalDate.parse(startDateStr);
        LocalDate endDate = LocalDate.parse(endDateStr);

        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1; // inclusive
        double totalAmount = days * car.getRentPerDay();

        Booking booking = new Booking(carId, userId, startDate, endDate, totalAmount);
        return bookingRepository.save(booking);
    }

    public List<Map<String, Object>> getAllBookingsDetailed() {
        List<Booking> bookings = bookingRepository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();

        for (Booking b : bookings) {
            Map<String, Object> data = new HashMap<>();
            data.put("id", b.getId());
            data.put("startDate", b.getStartDate());
            data.put("endDate", b.getEndDate());
            data.put("totalAmount", b.getTotalAmount());
            data.put("status", b.getStatus());

            carRepository.findById(b.getCarId()).ifPresent(car -> data.put("car", car));
            // 🔹 You'll need userRepo here
            userRepository.findById(b.getUserId()).ifPresent(user -> data.put("user", user));

            result.add(data);
        }
        return result;
    }


    public List<Booking> getBookingsByUser(Long userId) {
        return bookingRepository.findByUserId(userId);
    }

    public Booking updateBookingStatus(Long bookingId, String status) throws Exception {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new Exception("Booking not found"));

        booking.setStatus(status);
        Booking updatedBooking = bookingRepository.save(booking);

        // 🔹 Mark car unavailable if booking approved
        if ("APPROVED".equalsIgnoreCase(status)) {
            Car car = carRepository.findById(booking.getCarId())
                    .orElseThrow(() -> new Exception("Car not found"));
            car.setAvailable(false);
            carRepository.save(car);
        }

        return updatedBooking;
    }

    
    
    
    
}

