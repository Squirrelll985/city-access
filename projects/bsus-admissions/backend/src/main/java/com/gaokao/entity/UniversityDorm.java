package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 院校宿舍房型
 */
@Data
@TableName("college_dormitory")
public class UniversityDorm {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotNull(message = "请选择院校")
    @TableField("college_id")
    private Long universityId;

    private String campus;

    @NotBlank(message = "房型名称不能为空")
    private String roomType;

    private Integer bedCount;

    private Integer price;

    /** 有无空调 */
    private Integer hasAircon;

    /** 有无热水器 */
    private Integer hasWaterHeater;

    /** 有无独立卫浴 */
    private Integer hasPrivateBath;

    /** 食堂情况 */
    private String canteenInfo;

    /** 网费 */
    private String networkFee;

    /** 设施，逗号分隔 */
    private String facilities;

    private String description;

    /** 图片路径，逗号分隔 */
    private String imageUrls;

    @TableField("sort")
    private Integer sortOrder;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String universityName;

    /** 前端用：图片数组 */
    public List<String> getImageList() {
        if (imageUrls == null || imageUrls.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(imageUrls.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /** 前端用：设施数组 */
    public List<String> getFacilityList() {
        if (facilities == null || facilities.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(facilities.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
