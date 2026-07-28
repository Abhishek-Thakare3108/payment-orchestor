package com.zetheta.paymentorchestrator.util;

import com.zetheta.paymentorchestrator.dto.PaymentResponse;
import com.zetheta.paymentorchestrator.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PaymentMapper {

    PaymentResponse toResponse(Payment payment);
}
