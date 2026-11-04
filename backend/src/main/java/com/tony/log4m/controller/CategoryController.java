package com.tony.log4m.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tony.log4m.models.dto.CreateCategoryDto;
import com.tony.log4m.models.dto.AddCategoryKeywordDto;
import com.tony.log4m.models.dto.UpdateCategoryDto;
import com.tony.log4m.models.entity.Bill;
import com.tony.log4m.models.entity.Category;
import com.tony.log4m.models.entity.CategoryKeyword;
import com.tony.log4m.exception.Log4mException;
import com.tony.log4m.models.vo.ResultVO;
import com.tony.log4m.service.BillService;
import com.tony.log4m.service.CategoryKeywordService;
import com.tony.log4m.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 分类管理Controller
 * 
 * @author Tony
 */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CategoryController {

    private final CategoryService categoryService;
    private final CategoryKeywordService categoryKeywordService;
    private final BillService billService;

    /**
     * 获取分页分类列表
     *
     * @param sortField 排序字段，目前仅支持 billCount（按关联账单数排序）
     * @param sortOrder 排序方向 asc/desc
     */
    @GetMapping
    public ResultVO<Page<Category>> pageQuery(
            @RequestParam(name = "current", defaultValue = "1") int current,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "sortField", required = false) String sortField,
            @RequestParam(name = "sortOrder", required = false) String sortOrder) {
        Page<Category> page = new Page<>(current, size);

        QueryWrapper<Category> queryWrapper = new QueryWrapper<>();
        queryWrapper.like(keyword != null && !keyword.trim().isEmpty(), "category_name", keyword);

        String billCountExpr = "(SELECT COUNT(*) FROM BILL b WHERE b.CATEGORY_ID = CATEGORY.CATEGORY_ID AND b.DELETED = 0)";
        boolean billCountSort = "billCount".equals(sortField)
                && ("asc".equalsIgnoreCase(sortOrder) || "desc".equalsIgnoreCase(sortOrder));
        if (billCountSort) {
            queryWrapper.select("CATEGORY.*", billCountExpr + " AS BILL_COUNT");
            queryWrapper.last("ORDER BY BILL_COUNT " + ("asc".equalsIgnoreCase(sortOrder) ? "ASC" : "DESC")
                    + ", CATEGORY_ID ASC");
        } else {
            queryWrapper.orderByAsc("parent_category_id")
                    .orderByAsc("category_id");
        }

        Page<Category> result = categoryService.page(page, queryWrapper);
        return ResultVO.success(result);
    }

    /**
     * 获取分类树
     */
    @GetMapping("/tree")
    public ResultVO<List<Category>> getCategoryTree() {
        List<Category> categories = categoryService.list();
        // TODO: 构建树形结构，这里暂时返回所有分类
        return ResultVO.success(categories);
    }

    /**
     * 获取所有分类
     */
    @GetMapping("/all")
    public ResultVO<List<Category>> getAllCategories() {
        List<Category> categories = categoryService.list();
        return ResultVO.success(categories);
    }

    /**
     * 各分类关联的账单数（key: 分类ID）
     */
    @GetMapping("/bill-counts")
    public ResultVO<Map<String, Long>> billCounts() {
        QueryWrapper<Bill> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("category_id as categoryId", "count(*) as cnt")
                .groupBy("category_id");

        Map<String, Long> counts = new HashMap<>();
        for (Map<String, Object> row : billService.listMaps(queryWrapper)) {
            // H2 的 listMaps 键大小写不稳定，统一小写后取值
            Map<String, Object> lowerRow = new HashMap<>();
            row.forEach((key, value) -> lowerRow.put(key.toLowerCase(), value));
            Object id = lowerRow.containsKey("categoryid") ? lowerRow.get("categoryid") : lowerRow.get("category_id");
            Object cnt = lowerRow.get("cnt");
            if (id != null && cnt != null) {
                counts.put(String.valueOf(id), ((Number) cnt).longValue());
            }
        }
        return ResultVO.success(counts);
    }

    /**
     * 根据ID获取分类
     */
    @GetMapping("/{id}")
    public ResultVO<Category> getById(@PathVariable Long id) {
        Category category = categoryService.getById(id);
        if (category == null) {
            return ResultVO.error("分类不存在");
        }
        return ResultVO.success(category);
    }

    /**
     * 创建分类
     */
    @PostMapping
    public ResultVO<Category> create(@Valid @RequestBody CreateCategoryDto dto) {
        Category category = new Category();
        category.setCategoryName(dto.getCategoryName());
        category.setParentCategoryId(dto.getParentCategoryId());

        // 同步更新父分类名称
        if (category.getParentCategoryId() != null) {
            Optional.ofNullable(categoryService.getById(category.getParentCategoryId())).ifPresent(parentCategory -> {
                category.setParentCategoryName(parentCategory.getCategoryName());
            });
        }

        boolean saved = categoryService.save(category);
        if (saved) {
            return ResultVO.success(category);
        } else {
            return ResultVO.error("创建分类失败");
        }
    }

    /**
     * 更新分类
     */
    @PutMapping("/{id}")
    @Transactional
    public ResultVO<Boolean> update(@PathVariable Long id, @Valid @RequestBody UpdateCategoryDto dto) {
        Category category = categoryService.getById(id);
        if (category == null) {
            return ResultVO.error("分类不存在");
        }

        String oldCategoryName = category.getCategoryName();
        category.setCategoryName(dto.getCategoryName());
        category.setParentCategoryId(dto.getParentCategoryId());

        // 同步更新父分类名称
        if (category.getParentCategoryId() != null) {
            Optional.ofNullable(categoryService.getById(category.getParentCategoryId())).ifPresent(parentCategory -> {
                category.setParentCategoryName(parentCategory.getCategoryName());
            });
        } else {
            category.setParentCategoryName(null);
        }

        boolean updated = categoryService.updateById(category);
        if (updated) {
            categoryKeywordService.renameCategory(oldCategoryName, category.getCategoryName());
        }
        return ResultVO.success(updated);
    }

    /**
     * 删除分类
     */
    @DeleteMapping("/{id}")
    @Transactional
    public ResultVO<Boolean> delete(@PathVariable Long id) {
        Category category = categoryService.getById(id);
        boolean deleted = categoryService.deleteById(id);
        if (deleted) {
            categoryKeywordService.removeCategory(category.getCategoryName());
        }
        return ResultVO.success(deleted);
    }

    /**
     * 查询指定分类的自动分类关键词。
     */
    @GetMapping("/{id}/keywords")
    public ResultVO<List<CategoryKeyword>> getKeywords(@PathVariable Long id) {
        Category category = categoryService.getById(id);
        return ResultVO.success(categoryKeywordService.listByCategoryName(category.getCategoryName()));
    }

    /**
     * 为指定分类添加自动分类关键词。
     */
    @PostMapping("/{id}/keywords")
    public ResultVO<CategoryKeyword> addKeyword(
            @PathVariable Long id,
            @Valid @RequestBody AddCategoryKeywordDto dto) {
        Category category = categoryService.getById(id);
        CategoryKeywordService.KeywordAddResult result =
                categoryKeywordService.addKeyword(category.getCategoryName(), dto.getKeyword());
        return switch (result.status()) {
            case CREATED -> ResultVO.success(result.mapping(), "关键词添加成功");
            case EXISTS -> ResultVO.success(result.mapping(), "该分类关键词已存在");
            case CONFLICT -> throw new Log4mException(
                    "关键词已属于其他分类：" + result.mapping().getCategoryName());
        };
    }
}
