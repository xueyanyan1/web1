package com.jscm.yxtyg.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 需求导入单条失败明细VO
 */
@Data
public class RequirementImportFailureVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer rowIndex;
    private String reqNo;
    private String reason;
}
