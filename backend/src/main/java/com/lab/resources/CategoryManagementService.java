package com.lab.resources;

import com.lab.identity.NameRequest;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Duplicate names and deleting a category that is still used are caught by the database constraints. */
@Service
public class CategoryManagementService {
    private static final String NAME_TAKEN = "A category with this name already exists";

    private final ResourceCategoryRepository categories;

    public CategoryManagementService(ResourceCategoryRepository categories) {
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<ResourceCategory> listCategories() {
        return categories.findAllByOrderByNameAsc();
    }

    @Transactional
    public void createCategory(NameRequest request) {
        writeOrConflict(() -> categories.saveAndFlush(new ResourceCategory(request.name())), NAME_TAKEN);
    }

    @Transactional
    public void renameCategory(Long id, NameRequest request) {
        findCategory(id).setName(request.name());
        writeOrConflict(categories::flush, NAME_TAKEN);
    }

    @Transactional
    public void deleteCategory(Long id) {
        categories.delete(findCategory(id));
        writeOrConflict(categories::flush, "The category is still used by resources");
    }

    private ResourceCategory findCategory(Long id) {
        return categories.findById(id).orElseThrow(() -> new ResourceRequestException("Category not found"));
    }

    private static void writeOrConflict(Runnable write, String message) {
        try {
            write.run();
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceConflictException(message);
        } catch (OptimisticLockingFailureException ex) {
            throw new ResourceRequestException("Category not found");
        }
    }
}
