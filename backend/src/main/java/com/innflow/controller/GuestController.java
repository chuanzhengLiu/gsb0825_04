package com.innflow.controller;

import com.innflow.dto.Mappers;
import com.innflow.exception.BusinessException;
import com.innflow.exception.NotFoundException;
import com.innflow.model.Booking;
import com.innflow.model.Guest;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.GuestRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class GuestController {

    private final GuestRepository guestRepository;
    private final BookingRepository bookingRepository;

    public GuestController(GuestRepository guestRepository, BookingRepository bookingRepository) {
        this.guestRepository = guestRepository;
        this.bookingRepository = bookingRepository;
    }

    @GetMapping("/api/orders/{id}/guests")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listByBooking(@PathVariable Long id) {
        if (!bookingRepository.existsById(id)) {
            throw new NotFoundException("订单不存在");
        }
        return guestRepository.findByBookingId(id).stream().map(Mappers::toMap).toList();
    }

    @PostMapping("/api/orders/{id}/guests")
    @Transactional
    public Map<String, Object> create(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("订单不存在"));
        String name = body.get("name") == null ? null : body.get("name").toString();
        if (name == null || name.isBlank()) {
            throw new BusinessException("入住人姓名不能为空");
        }
        Guest guest = new Guest();
        guest.setBooking(booking);
        guest.setName(name);
        guest.setIdCard(body.get("idCard") == null ? null : body.get("idCard").toString());
        guest.setPhone(body.get("phone") == null ? null : body.get("phone").toString());
        return Mappers.toMap(guestRepository.save(guest));
    }

    @PutMapping("/api/guests/{id}")
    @Transactional
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Guest guest = guestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("入住人不存在"));
        if (body.get("name") != null) {
            guest.setName(body.get("name").toString());
        }
        if (body.get("idCard") != null) {
            guest.setIdCard(body.get("idCard").toString());
        }
        if (body.get("phone") != null) {
            guest.setPhone(body.get("phone").toString());
        }
        return Mappers.toMap(guestRepository.save(guest));
    }

    @DeleteMapping("/api/guests/{id}")
    public void delete(@PathVariable Long id) {
        if (!guestRepository.existsById(id)) {
            throw new NotFoundException("入住人不存在");
        }
        guestRepository.deleteById(id);
    }

    @GetMapping("/api/guests")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> search(@RequestParam(required = false) String name) {
        List<Guest> guests = (name == null || name.isBlank())
                ? guestRepository.findAll()
                : guestRepository.findByNameContaining(name);
        return guests.stream().map(Mappers::toMap).toList();
    }
}
