package com.jscm.yxtyg.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.alibaba.excel.annotation.write.style.ContentRowHeight;
import com.alibaba.excel.annotation.write.style.HeadRowHeight;
import com.alibaba.excel.annotation.write.style.HeadStyle;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 需求信息Excel导入DTO
 */
@Data
@HeadRowHeight(20)
@ContentRowHeight(18)
@HeadStyle(fillForegroundColor = 44)
public class RequirementExcelDTO {

    @ExcelProperty("需求编号")
    @ColumnWidth(18)
    private String reqNo;

    @ExcelProperty("需求名称")
    @ColumnWidth(30)
    private String reqName;

    @ExcelProperty("需求描述")
    @ColumnWidth(40)
    private String reqDesc;

    @ExcelProperty("产品经理")
    @ColumnWidth(12)
    private String productManager;

    @ExcelProperty("归属系统")
    @ColumnWidth(20)
    private String systemName;

    @ExcelProperty("初核工作量（人天）")
    @ColumnWidth(18)
    private BigDecimal initialWorkload;

    @ExcelProperty("初核金额（元）")
    @ColumnWidth(18)
    private BigDecimal initialAmount;
}
