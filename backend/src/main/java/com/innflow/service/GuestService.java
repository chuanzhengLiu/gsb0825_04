package com.innflow.service;

import com.innflow.common.BusinessException;
import com.innflow.dto.GuestRequest;
import com.innflow.entity.Guest;
import com.innflow.repository.GuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GuestService {

    private final GuestRepository guestRepository;

    @Transactional(readOnly = true)
    public List<Guest> findAll() {
        return guestRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Guest findById(Long id) {
        return guestRepository.findById(id)
                .orElseThrow(() -> new BusinessException("客人不存在: " + id));
    }

    @Transactional(readOnly = true)
    public List<Guest> findByBooking(Long bookingId) {
        return guestRepository.findByBookingId(bookingId);
    }

    @Transactional
    public Guest create(GuestRequest req) {
        Guest g = new Guest();
        apply(g, req);
        return guestRepository.save(g);
    }

    @Transactional
    public Guest update(Long id, GuestRequest req) {
        Guest g = findById(id);
        apply(g, req);
        return guestRepository.save(g);
    }

    @Transactional
    public Guest syncToPolice(Long id) {
        Guest g = findById(id);
        g.setSyncedToPolice(true);
        return guestRepository.save(g);
    }

    @Transactional
    public void delete(Long id) {
        guestRepository.deleteById(id);
    }

    private void apply(Guest g, GuestRequest req) {
        g.setBookingId(req.getBookingId());
        g.setName(req.getName());
        g.setPhone(req.getPhone());
        g.setIdCard(req.getIdCard());
        g.setGender(req.getGender());
        g.setCheckInTime(req.getCheckInTime());
        g.setCheckOutTime(req.getCheckOutTime());
        g.setNote(req.getNote());
    }
}
