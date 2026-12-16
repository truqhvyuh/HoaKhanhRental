package com.hoakhanh.rental.service.room;

import com.hoakhanh.rental.model.dto.room.ServiceDtos;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.AreaService;
import com.hoakhanh.rental.model.entity.room.RentalArea;
import com.hoakhanh.rental.model.entity.room.AreaServicePrice;
import com.hoakhanh.rental.model.repository.room.AreaServiceRepository;
import com.hoakhanh.rental.model.repository.room.AreaServicePriceRepository;
import com.hoakhanh.rental.service.account.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class AreaServiceService {

    private static final Set<String> METHODS =
            Set.of("FIXED", "PER_PERSON", "PER_METER");

    private final AreaServiceRepository serviceRepository;
    private final AreaServicePriceRepository priceRepository;
    private final RentalAreaService areaService;
    private final CurrentUserService currentUser;

    public AreaServiceService(AreaServiceRepository serviceRepository,
                              AreaServicePriceRepository priceRepository,
                              RentalAreaService areaService,
                              CurrentUserService currentUser) {
        this.serviceRepository = serviceRepository;
        this.priceRepository = priceRepository;
        this.areaService = areaService;
        this.currentUser = currentUser;
    }

    private ServiceDtos.Item toItem(AreaService s) {
        List<AreaServicePrice> prices =
                priceRepository.findByService_IdOrderByEffectiveFromDesc(s.getId());
        LocalDate today = LocalDate.now();
        BigDecimal current = prices.stream()
                .filter(p -> !p.getEffectiveFrom().isAfter(today)
                        && (p.getEffectiveTo() == null
                            || !p.getEffectiveTo().isBefore(today)))
                .map(AreaServicePrice::getPrice)
                .findFirst().orElse(null);
        return new ServiceDtos.Item(s.getId(), s.getRentalArea().getId(),
                s.getName(), s.getUnit(), s.getBillingMethod(), s.isActive(),
                current,
                prices.stream().map(p -> new ServiceDtos.PriceItem(
                        p.getId(), p.getPrice(),
                        p.getEffectiveFrom(), p.getEffectiveTo())).toList());
    }

    @Transactional(readOnly = true)
    public List<ServiceDtos.Item> listByArea(Long areaId, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        areaService.requireOwnedArea(areaId, landlord);
        return serviceRepository.findByRentalArea_IdOrderByNameAsc(areaId)
                .stream().map(this::toItem).toList();
    }

    @Transactional
    public ServiceDtos.Item create(Long areaId,
                                   ServiceDtos.CreateServiceRequest request, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        RentalArea area = areaService.requireOwnedArea(areaId, landlord);
        if (!METHODS.contains(request.billingMethod())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cách tính không hợp lệ");
        }
        AreaService s = new AreaService();
        s.setRentalArea(area);
        s.setName(request.name().trim());
        s.setUnit(request.unit().trim());
        s.setBillingMethod(request.billingMethod());
        s.setActive(true);
        AreaService saved = serviceRepository.save(s);
        AreaServicePrice price = new AreaServicePrice();
        price.setService(saved);
        price.setPrice(request.price());
        price.setEffectiveFrom(request.effectiveFrom());
        priceRepository.save(price);
        return toItem(saved);
    }

    private AreaService requireOwnedService(Long serviceId, User landlord) {
        AreaService s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy dịch vụ"));
        if (!s.getRentalArea().getLandlord().getId().equals(landlord.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Không tìm thấy dịch vụ");
        }
        return s;
    }

    @Transactional
    public ServiceDtos.Item changePrice(Long serviceId,
                                        ServiceDtos.ChangePriceRequest request, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        AreaService service = requireOwnedService(serviceId, landlord);
        List<AreaServicePrice> prices =
                priceRepository.findByService_IdOrderByEffectiveFromDesc(serviceId);
        LocalDate from = request.effectiveFrom();
        // Khong chong khoang hieu luc, khong ghi de gia da dung.
        for (AreaServicePrice p : prices) {
            if (p.getEffectiveTo() != null
                    && !from.isAfter(p.getEffectiveTo())
                    && !from.isBefore(p.getEffectiveFrom())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ngày hiệu lực nằm trong khoảng giá cũ đã kết thúc");
            }
            if (p.getEffectiveTo() == null && !from.isAfter(p.getEffectiveFrom())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ngày hiệu lực mới phải sau ngày bắt đầu của giá hiện tại");
            }
        }
        for (AreaServicePrice p : prices) {
            if (p.getEffectiveTo() == null) {
                p.setEffectiveTo(from.minusDays(1));
                priceRepository.save(p);
            }
        }
        AreaServicePrice price = new AreaServicePrice();
        price.setService(service);
        price.setPrice(request.price());
        price.setEffectiveFrom(from);
        priceRepository.save(price);
        return toItem(service);
    }

    @Transactional
    public ServiceDtos.Item setActive(Long serviceId, boolean active, Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        AreaService service = requireOwnedService(serviceId, landlord);
        service.setActive(active);
        return toItem(serviceRepository.save(service));
    }
}
