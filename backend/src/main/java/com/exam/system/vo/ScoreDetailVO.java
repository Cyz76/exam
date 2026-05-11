package com.exam.system.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class ScoreDetailVO extends ScoreVO {
    private List<ScoreAnswerVO> answers = new ArrayList<>();
}
