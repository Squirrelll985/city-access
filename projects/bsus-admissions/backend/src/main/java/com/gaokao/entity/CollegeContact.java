package com.gaokao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 院校联系方式 */
@Data
@TableName("college_contact")
public class CollegeContact {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long collegeId;

    private String phone;

    private String email;

    private String address;

    private String postcode;
}
