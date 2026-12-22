package com.ts.demo.modules.item.service;

import com.ts.demo.modules.commons.util.PageResponse;
import com.ts.demo.modules.item.dto.ItemRequest;
import com.ts.demo.modules.item.dto.ItemResponse;

public interface ItemService {

    ItemResponse create(ItemRequest request);

    ItemResponse update(Long id, ItemRequest request);

    ItemResponse getById(Long id);

    PageResponse<ItemResponse> getAll(String search, String category, int page, int size, String sortBy, String sortDir);

    void delete(Long id);
}
