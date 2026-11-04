package com.tony.log4m.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AddCategoryKeywordDto {

    @NotBlank(message = "关键词不能为空")
    @Size(max = 255, message = "关键词不能超过255个字符")
    private String keyword;
}
