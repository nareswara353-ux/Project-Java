package com.example.enterprise.application.service;

import com.example.enterprise.application.port.CategoryService;
import com.example.enterprise.domain.category.Category;
import com.example.enterprise.domain.port.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    public Category create(CreateCommand command) {
        String slug = generateUniqueSlug(command.name());

        if (command.parentId() != null) {
            categoryRepository.findById(command.parentId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Parent category not found: " + command.parentId()));
        }

        Category category = new Category(
                UUID.randomUUID(),
                command.name().trim(),
                slug,
                command.parentId(),
                command.description(),
                command.sortOrder(),
                Instant.now(),
                null
        );
        Category saved = categoryRepository.save(category);
        log.info("Category created: id={}, slug={}, parent={}", saved.id(), saved.slug(), saved.parentId());
        return saved;
    }

    @Override
    public Category update(UUID id, UpdateCommand command) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found: " + id));

        String newSlug = generateUniqueSlugExcluding(command.name(), id);
        Category updated = existing.withDetails(
                command.name().trim(), newSlug, command.description(), command.sortOrder());
        return categoryRepository.save(updated);
    }

    @Override
    public Category move(UUID id, UUID newParentId) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found: " + id));

        if (newParentId != null) {
            if (newParentId.equals(id)) {
                throw new IllegalArgumentException("Category cannot be its own parent");
            }
            categoryRepository.findById(newParentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Parent category not found: " + newParentId));
            if (wouldCreateCycle(id, newParentId)) {
                throw new IllegalArgumentException("Move would create a cycle in the category tree");
            }
        }

        return categoryRepository.save(existing.withParent(newParentId));
    }

    @Override
    @Transactional(readOnly = true)
    public Category getById(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> listAll() {
        return categoryRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryNode> buildTree() {
        List<Category> all = categoryRepository.findAll();
        Map<UUID, List<Category>> byParent = new HashMap<>();
        List<Category> roots = new ArrayList<>();
        for (Category c : all) {
            if (c.parentId() == null) {
                roots.add(c);
            } else {
                byParent.computeIfAbsent(c.parentId(), k -> new ArrayList<>()).add(c);
            }
        }
        List<CategoryNode> result = new ArrayList<>();
        for (Category root : roots) {
            result.add(buildNode(root, byParent));
        }
        return result;
    }

    @Override
    public void delete(UUID id) {
        if (categoryRepository.hasChildren(id)) {
            throw new IllegalArgumentException(
                    "Category has children; move or delete them first");
        }
        categoryRepository.deleteById(id);
        log.info("Category deleted: id={}", id);
    }

    private CategoryNode buildNode(Category category, Map<UUID, List<Category>> byParent) {
        List<CategoryNode> children = byParent.getOrDefault(category.id(), List.of())
                .stream()
                .map(child -> buildNode(child, byParent))
                .toList();
        return new CategoryNode(category, children);
    }

    private boolean wouldCreateCycle(UUID movingId, UUID newParentId) {
        Set<UUID> visited = new HashSet<>();
        UUID current = newParentId;
        while (current != null) {
            if (current.equals(movingId)) {
                return true;
            }
            if (!visited.add(current)) {
                return true;
            }
            current = categoryRepository.findById(current)
                    .map(Category::parentId)
                    .orElse(null);
        }
        return false;
    }

    private String generateUniqueSlug(String name) {
        String base = slugify(name);
        return makeUnique(base, null);
    }

    private String generateUniqueSlugExcluding(String name, UUID excludeId) {
        String base = slugify(name);
        return makeUnique(base, excludeId);
    }

    private String makeUnique(String base, UUID excludeId) {
        String candidate = base;
        int suffix = 2;
        while (true) {
            var found = categoryRepository.findBySlug(candidate);
            if (found.isEmpty() || found.get().id().equals(excludeId)) {
                return candidate;
            }
            candidate = base + "-" + suffix++;
            if (suffix > 1000) {
                throw new IllegalStateException("Could not generate unique slug for " + base);
            }
        }
    }

    private String slugify(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        String slug = normalized.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "category" : slug;
    }
}
