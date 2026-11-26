package com.example.studentmanagement.dto;

import lombok.Data;

/** 分数段分布。 */
@Data
public class ScoreBucket {
    private String label;
    private Long total;
}
