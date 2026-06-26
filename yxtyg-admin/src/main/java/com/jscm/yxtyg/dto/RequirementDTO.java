package com.jscm.yxtyg.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 需求信息新增/编辑请求体
 */
@Data
public class RequirementDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID，新增时为空 */
    private Long id;

    /** 需求编号 */
    private String reqNo;

    /** 需求名称 */
    private String reqName;

    /** 需求描述 */
    private String reqDesc;

    /** 产品经理 */
    private String productManager;

    /** 归属系统 */
    private String systemName;

    /** 初核工作量（人天） */
    private BigDecimal initialWorkload;

    /** 初核金额（元） */
    private BigDecimal initialAmount;

    /** 最终核定工作量（人天） */
    private BigDecimal finalWorkload;

    /** 状态 0-待填写 1-已填写 2-已核定 */
    private Integer status;
}
