package com.jscm.yxtyg.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class RequirementQueryDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private String reqNo;
    private String reqName;
    private String productManager;
    private String systemName;
    private Integer status;
    private Long current = 1L;
    private Long size = 10L;
}
