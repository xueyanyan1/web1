package com.jscm.yxtyg.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 需求信息实体类
 */
@Data
@TableName("t_requirement")
public class Requirement implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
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

    /** 核减工作量 */
    private BigDecimal reducedWorkload;

    /** 状态 0-待填写 1-已填写 2-已核定 */
    private Integer status;

    /** 创建人/导入人 */
    private String creator;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
