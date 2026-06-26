package com.jscm.yxtyg.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 需求批量导入结果VO
 */
@Data
public class RequirementImportResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer totalCount;
    private Integer successCount;
    private Integer failCount;
    private List<RequirementImportFailureVO> failures = new ArrayList<>();
}
