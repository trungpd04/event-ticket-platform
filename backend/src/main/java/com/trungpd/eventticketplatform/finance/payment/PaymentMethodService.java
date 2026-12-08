package com.trungpd.eventticketplatform.finance.payment;

import com.trungpd.eventticketplatform.common.constant.Constants;
import com.trungpd.eventticketplatform.events.entity.OptionSetValue;
import com.trungpd.eventticketplatform.events.repository.OptionSetValueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentMethodService implements IPaymentMethodService {

    private final OptionSetValueRepository optionSetValueRepository;

    public List<PaymentMethod> getActivePaymentMethods() {
        List<OptionSetValue> values = optionSetValueRepository
                .findAllByOptionSetCodeAndStatusOrderBySortOrderAsc(
                        Constants.OptionSet.Payment.METHODS_CODE, Constants.ACTIVE);

        if (values.isEmpty()) {
            return getDefaultPaymentMethods();
        }

        return values.stream()
                .map(this::toPaymentMethod)
                .toList();
    }

    public boolean isSupported(PaymentProviderType providerType) {
        return getActivePaymentMethods().stream()
                .anyMatch(method -> method.getCode().equalsIgnoreCase(providerType.name()) && method.isActive());
    }

    private List<PaymentMethod> getDefaultPaymentMethods() {
        return Arrays.stream(PaymentProviderType.values())
                .filter(type -> type != PaymentProviderType.MOCK)
                .map(type -> PaymentMethod.builder()
                        .code(type.name())
                        .name(type.name())
                        .description("")
                        .active(true)
                        .build())
                .toList();
    }

    private PaymentMethod toPaymentMethod(OptionSetValue value) {
        return PaymentMethod.builder()
                .code(value.getCode())
                .name(value.getName())
                .description(value.getValue())
                .active(true)
                .build();
    }
}
