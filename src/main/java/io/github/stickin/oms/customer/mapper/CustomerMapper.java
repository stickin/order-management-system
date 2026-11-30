package io.github.stickin.oms.customer.mapper;

import io.github.stickin.oms.customer.dto.CustomerRequest;
import io.github.stickin.oms.customer.dto.CustomerResponse;
import io.github.stickin.oms.customer.model.Customer;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    CustomerResponse toResponse(Customer customer);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", defaultValue = "ACTIVE")
    Customer toEntity(CustomerRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    void updateEntity(CustomerRequest request, @MappingTarget Customer customer);
}
