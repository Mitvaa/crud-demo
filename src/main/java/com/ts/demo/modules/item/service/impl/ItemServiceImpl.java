package com.ts.demo.modules.item.service.impl;

import com.ts.demo.modules.commons.exception.AppException;
import com.ts.demo.modules.commons.util.PageResponse;
import com.ts.demo.modules.item.dto.ItemRequest;
import com.ts.demo.modules.item.dto.ItemResponse;
import com.ts.demo.modules.item.entity.Item;
import com.ts.demo.modules.item.repository.ItemRepository;
import com.ts.demo.modules.item.service.ItemService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public ItemResponse create(ItemRequest request) {
        if (itemRepository.existsByNameIgnoreCaseAndIsDeletedFalse(request.getName().trim())) {
            throw AppException.conflict("Item already exists with name: " + request.getName());
        }

        Item item = modelMapper.map(request, Item.class);
        item.setName(request.getName().trim());
        Item saved = itemRepository.save(item);
        log.info("Created item with id={}", saved.getId());
        return modelMapper.map(saved, ItemResponse.class);
    }

    @Override
    @Transactional
    public ItemResponse update(Long id, ItemRequest request) {
        Item existing = findActiveEntity(id);
        modelMapper.map(request, existing);
        existing.setName(request.getName().trim());
        Item updated = itemRepository.save(existing);
        log.info("Updated item with id={}", updated.getId());
        return modelMapper.map(updated, ItemResponse.class);
    }

    @Override
    public ItemResponse getById(Long id) {
        return modelMapper.map(findActiveEntity(id), ItemResponse.class);
    }

    @Override
    public PageResponse<ItemResponse> getAll(String search, String category, int page, int size, String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<Item> spec = buildSpecification(search, category);
        Page<ItemResponse> result = itemRepository.findAll(spec, pageable)
                .map(item -> modelMapper.map(item, ItemResponse.class));
        return PageResponse.from(result);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Item existing = findActiveEntity(id);
        existing.setIsDeleted(true);
        existing.setIsActive(false);
        itemRepository.save(existing);
        log.info("Soft-deleted item with id={}", id);
    }

    private Item findActiveEntity(Long id) {
        return itemRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> AppException.notFound("Item not found with id: " + id));
    }

    private Specification<Item> buildSpecification(String search, String category) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            if (StringUtils.hasText(category)) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
