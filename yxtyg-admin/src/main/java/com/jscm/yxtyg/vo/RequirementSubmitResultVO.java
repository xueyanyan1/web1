package com.jscm.yxtyg.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class RequirementSubmitResultVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String reqNo;
    private BigDecimal initialWorkload;
    private BigDecimal finalWorkload;
    private BigDecimal reducedWorkload;
    private Integer status;
}
