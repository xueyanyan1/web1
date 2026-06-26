package com.jscm.yxtyg.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class RequirementPendingVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String reqNo;
    private String reqName;
    private String reqDesc;
    private String productManager;
    private String systemName;
    private BigDecimal initialWorkload;
    private BigDecimal initialAmount;
    private BigDecimal finalWorkload;
    private BigDecimal reducedWorkload;
    private Integer status;
}
