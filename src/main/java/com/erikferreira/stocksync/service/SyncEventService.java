package com.erikferreira.stocksync.service;

import com.erikferreira.stocksync.service.validation.PageableSortValidator;

import com.erikferreira.stocksync.dto.syncEvent.SyncEventInsertDTO;
import com.erikferreira.stocksync.dto.syncEvent.SyncEventResponseDTO;
import com.erikferreira.stocksync.dto.syncEvent.SyncEventFilterDTO;
import jakarta.persistence.criteria.Predicate;
import com.erikferreira.stocksync.entity.Order;
import com.erikferreira.stocksync.entity.Product;
import com.erikferreira.stocksync.entity.SalesChannel;
import com.erikferreira.stocksync.entity.SyncEvent;
import com.erikferreira.stocksync.entity.enums.SyncStatus;
import com.erikferreira.stocksync.repository.SyncEventRepository;
import com.erikferreira.stocksync.service.exceptions.InvalidSyncEventException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
@Validated
public class SyncEventService {

    private final SyncEventRepository repository;
    private final ProductService productService;
    private final SalesChannelService salesChannelService;
    private final OrderService orderService;

    @Transactional(readOnly = true)
    public Page<SyncEventResponseDTO> search(@Valid SyncEventFilterDTO filter, Pageable pageable) {
        PageableSortValidator.validate(pageable, PageableSortValidator.Resource.SYNC_EVENT);
        return repository.findAll((root, query, builder) -> {
            var conditions = new ArrayList<Predicate>();
            if (filter.status() != null) conditions.add(builder.equal(root.get("status"), filter.status()));
            if (filter.productId() != null) conditions.add(builder.equal(root.get("product").get("id"), filter.productId()));
            if (filter.salesChannelId() != null) conditions.add(builder.equal(root.get("salesChannel").get("id"), filter.salesChannelId()));
            if (filter.orderId() != null) conditions.add(builder.equal(root.get("order").get("id"), filter.orderId()));
            if (filter.externalOrderId() != null && !filter.externalOrderId().isBlank()) {
                conditions.add(builder.equal(root.get("externalOrderId"), filter.externalOrderId().trim()));
            }
            if ("PRODUCT".equals(filter.scope())) conditions.add(builder.isNotNull(root.get("product")));
            if ("ORDER".equals(filter.scope())) conditions.add(builder.or(
                    builder.isNotNull(root.get("order")), builder.isNotNull(root.get("externalOrderId"))));
            return builder.and(conditions.toArray(Predicate[]::new));
        }, pageable).map(this::toResponseDTO);
    }

    @Transactional(readOnly = true)
    public Page<SyncEventResponseDTO> findHistoryByProduct(Long productId, Pageable pageable) {
        PageableSortValidator.validate(pageable, PageableSortValidator.Resource.SYNC_EVENT);
        return repository.findByProductIdOrderByTimestampDesc(productId, pageable).map(this::toResponseDTO);
    }

    @Transactional(readOnly = true)
    public Page<SyncEventResponseDTO> findFailedEvents(Pageable pageable) {
        PageableSortValidator.validate(pageable, PageableSortValidator.Resource.SYNC_EVENT);
        return repository.findByStatus(SyncStatus.FAILURE, pageable).map(this::toResponseDTO);
    }
    @Transactional
    public SyncEventResponseDTO registerEvent(@Valid SyncEventInsertDTO dto) {
        validateStatusConsistency(dto);

        SalesChannel salesChannel = salesChannelService.getSalesChannelEntityById(dto.salesChannelId());

        Order order = dto.orderId() != null ? orderService.getOrderEntityById(dto.orderId()) : null;
        Product product = dto.productId() != null ? productService.getProductEntityById(dto.productId()) : null;


        SyncEvent entity = SyncEvent.builder().product(product).salesChannel(salesChannel).order(order).timestamp(Instant.now()).status(dto.status()).errorMessage(safeStoredErrorMessage(dto.errorMessage())).externalOrderId(dto.externalOrderId()).build();

        repository.save(entity);

        return toResponseDTO(entity);
    }

    @Transactional
    public void registerOrderSuccess(Long salesChannelId, Long orderId, String externalOrderId) {
        registerEvent(new SyncEventInsertDTO(
                null,
                salesChannelId,
                orderId,
                externalOrderId,
                SyncStatus.SUCCESS,
                null));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registerOrderFailure(Long salesChannelId, String externalOrderId, RuntimeException exception) {
        String errorMessage = safeErrorMessage(exception);

        registerEvent(new SyncEventInsertDTO(
                null,
                salesChannelId,
                null,
                externalOrderId,
                SyncStatus.FAILURE,
                errorMessage));
    }

    @Transactional
    public void registerStockSuccess(Long productId, Long salesChannelId) {
        registerEvent(new SyncEventInsertDTO(
                productId,
                salesChannelId,
                null,
                null,
                SyncStatus.SUCCESS,
                null));
    }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registerStockFailure(Long productId, Long salesChannelId, RuntimeException exception) {
        String errorMessage = safeErrorMessage(exception);

        registerEvent(new SyncEventInsertDTO(
                productId,
                salesChannelId,
                null,
                null,
                SyncStatus.FAILURE,
                errorMessage
        ));
    }

    @Transactional
    public void registerListingStatusSuccess(Long productId, Long salesChannelId) {
        registerEvent(new SyncEventInsertDTO(
                productId,
                salesChannelId,
                null,
                null,
                SyncStatus.SUCCESS,
                null));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registerListingStatusFailure(
            Long productId,
            Long salesChannelId,
            RuntimeException exception) {
        registerEvent(new SyncEventInsertDTO(
                productId,
                salesChannelId,
                null,
                null,
                SyncStatus.FAILURE,
                safeErrorMessage(exception)));
    }

    // helpers

    private void validateStatusConsistency(SyncEventInsertDTO dto) {
        boolean hasErrorMessage = dto.errorMessage() != null && !dto.errorMessage().isBlank();

        if (dto.status() == SyncStatus.FAILURE && !hasErrorMessage) {
            throw new InvalidSyncEventException("errorMessage is required when status is FAILURE");
        }

        if (dto.status() != SyncStatus.FAILURE && hasErrorMessage) {
            throw new InvalidSyncEventException("errorMessage must only be provided when status is FAILURE");
        }
    }

    private SyncEventResponseDTO toResponseDTO(SyncEvent syncEvent) {
        Long orderId = syncEvent.getOrder() != null ? syncEvent.getOrder().getId() : null;
        Long productId = syncEvent.getProduct() != null ? syncEvent.getProduct().getId() : null;

        return new SyncEventResponseDTO(syncEvent.getId(), productId, syncEvent.getSalesChannel().getId(), orderId, syncEvent.getExternalOrderId(), syncEvent.getTimestamp(), syncEvent.getStatus(), safeStoredErrorMessage(syncEvent.getErrorMessage()), syncEvent.getAttempts());
    }

    private String safeStoredErrorMessage(String message) {
        if (message == null) {
            return null;
        }
        return switch (message) {
            case "Marketplace integration failed", "Marketplace credential is not authorized",
                 "Insufficient stock", "Synchronization failed" -> message;
            default -> "Synchronization failed";
        };
    }

    private String safeErrorMessage(RuntimeException exception) {
        return switch (exception.getClass().getSimpleName()) {
            case "MarketplaceIntegrationException" -> "Marketplace integration failed";
            case "CredentialNotAuthorizedException" -> "Marketplace credential is not authorized";
            case "InsufficientStockException" -> "Insufficient stock";
            default -> "Synchronization failed";
        };
    }
}
