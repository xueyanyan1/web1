package com.jscm.yxtyg.service;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.RequirementDTO;
import com.jscm.yxtyg.dto.RequirementExcelDTO;
import com.jscm.yxtyg.dto.RequirementQueryDTO;
import com.jscm.yxtyg.vo.RequirementDetailVO;
import com.jscm.yxtyg.vo.RequirementImportResultVO;
import com.jscm.yxtyg.vo.RequirementPendingVO;
import com.jscm.yxtyg.vo.RequirementSubmitResultVO;

import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.List;

/**
 * 需求信息服务接口
 */
public interface RequirementService {

    /**
     * 批量导入需求
     *
     * @param list     Excel解析后的数据
     * @param fileName 原始文件名
     * @param operator 操作人
     * @return 导入结果
     */
    RequirementImportResultVO importRequirements(List<RequirementExcelDTO> list, String fileName, String operator);

    /**
     * 下载导入模板
     *
     * @param response HttpServletResponse
     */
    void downloadTemplate(HttpServletResponse response);

    /**
     * 查询产品经理的待填写需求列表
     *
     * @param queryDTO       查询条件
     * @param productManager 产品经理
     * @return 分页结果
     */
    PageResult<RequirementPendingVO> queryMyPendingList(RequirementQueryDTO queryDTO, String productManager);

    /**
     * 提交最终核定工作量
     *
     * @param id             需求ID
     * @param finalWorkload  最终核定工作量
     * @param productManager 产品经理
     * @return 提交结果
     */
    RequirementSubmitResultVO submitFinalWorkload(Long id, BigDecimal finalWorkload, String productManager);

    /**
     * 分页查询需求列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    PageResult<RequirementPendingVO> queryRequirementList(RequirementQueryDTO queryDTO);

    /**
     * 查询需求详情
     *
     * @param id 需求ID
     * @return 需求详情
     */
    RequirementDetailVO getRequirementDetail(Long id);

    /**
     * 新增需求
     *
     * @param dto      需求信息
     * @param operator 操作人
     */
    void addRequirement(RequirementDTO dto, String operator);

    /**
     * 编辑需求
     *
     * @param dto 需求信息
     */
    void updateRequirement(RequirementDTO dto);

    /**
     * 删除需求
     *
     * @param id 需求ID
     */
    void deleteRequirement(Long id);
}
