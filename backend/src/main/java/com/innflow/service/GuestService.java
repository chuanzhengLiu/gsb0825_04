package com.innflow.service;

import com.innflow.domain.Guest;
import com.innflow.repository.GuestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 客人登记服务。对接公安旅业系统接口预留：
 * 通过 innflow.public-security.enabled 开关控制，默认关闭仅本地登记。
 * 证件号等敏感信息不写入日志。
 */
@Service
public class GuestService {

    private static final Logger log = LoggerFactory.getLogger(GuestService.class);

    private final GuestRepository guestRepository;
    private final boolean psEnabled;
    private final String psEndpoint;

    public GuestService(GuestRepository guestRepository,
                        @Value("${innflow.public-security.enabled:false}") boolean psEnabled,
                        @Value("${innflow.public-security.endpoint:}") String psEndpoint) {
        this.guestRepository = guestRepository;
        this.psEnabled = psEnabled;
        this.psEndpoint = psEndpoint;
    }

    @Transactional
    public Guest register(Guest guest) {
        Guest saved = guestRepository.save(guest);
        if (psEnabled) {
            reportToPublicSecurity(saved);
        }
        return saved;
    }

    /**
     * 上报公安旅业系统（接口预留）。此处不做真实外发，仅打标记。
     * 只记录客人 id，不记录姓名/证件号等敏感字段。
     */
    private void reportToPublicSecurity(Guest guest) {
        log.info("上报公安旅业系统(预留): guestId={}, endpointConfigured={}",
                guest.getId(), psEndpoint != null && !psEndpoint.isBlank());
        guest.setReportedToPs(true);
        guestRepository.save(guest);
    }

    @Transactional(readOnly = true)
    public List<Guest> findAll() {
        return guestRepository.findAll();
    }
}
