package com.jscm.yxtyg.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.RequirementDTO;
import com.jscm.yxtyg.dto.RequirementExcelDTO;
import com.jscm.yxtyg.dto.RequirementQueryDTO;
import com.jscm.yxtyg.entity.Requirement;
import com.jscm.yxtyg.entity.RequirementImportLog;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.RequirementImportLogMapper;
import com.jscm.yxtyg.mapper.RequirementMapper;
import com.jscm.yxtyg.service.RequirementService;
import com.jscm.yxtyg.vo.RequirementDetailVO;
import com.jscm.yxtyg.vo.RequirementImportFailureVO;
import com.jscm.yxtyg.vo.RequirementImportResultVO;
import com.jscm.yxtyg.vo.RequirementPendingVO;
import com.jscm.yxtyg.vo.RequirementSubmitResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 需求信息服务实现类
 */
@Slf4j
@Service
public class RequirementServiceImpl extends ServiceImpl<RequirementMapper, Requirement> implements RequirementService {

    @Autowired
    private RequirementImportRowService requirementImportRowService;

    @Autowired
    private RequirementImportLogMapper requirementImportLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RequirementImportResultVO importRequirements(List<RequirementExcelDTO> list, String fileName, String operator) {
        log.info("开始批量导入需求，文件名：{}，共{}条数据，操作人：{}", fileName, list == null ? 0 : list.size(), operator);

        RequirementImportResultVO result = new RequirementImportResultVO();
        if (list == null || list.isEmpty()) {
            result.setTotalCount(0);
            result.setSuccessCount(0);
            result.setFailCount(0);
            saveImportLog(fileName, 0, 0, 0, operator, "[]");
            return result;
        }

        int totalCount = 0;
        int successCount = 0;
        int failCount = 0;
        List<RequirementImportFailureVO> failures = new ArrayList<>();
        Set<String> reqNoSet = new HashSet<>();

        for (int i = 0; i < list.size(); i++) {
            RequirementExcelDTO dto = list.get(i);
            int rowNum = i + 2;

            if (isEmptyRow(dto)) {
                continue;
            }
            totalCount++;

            String reqNo = dto.getReqNo() == null ? "" : dto.getReqNo().trim();
            if (StringUtils.hasText(reqNo)) {
                if (reqNoSet.contains(reqNo)) {
                    failures.add(buildFailure(rowNum, reqNo, "文件内需求编号重复"));
                    failCount++;
                    continue;
                }
                reqNoSet.add(reqNo);
            }

            RequirementImportFailureVO failure = validateAndConvert(dto, rowNum);
            if (failure != null) {
                failures.add(failure);
                failCount++;
                continue;
            }

            Requirement requirement = convertToEntity(dto, operator);
            try {
                requirementImportRowService.save(requirement);
                successCount++;
            } catch (DataIntegrityViolationException e) {
                log.warn("需求编号已存在，rowNum={}，reqNo={}", rowNum, reqNo);
                failures.add(buildFailure(rowNum, reqNo, "需求编号已存在"));
                failCount++;
            }
        }

        result.setTotalCount(totalCount);
        result.setSuccessCount(successCount);
        result.setFailCount(failCount);
        result.setFailures(failures);

        String detail = com.alibaba.fastjson2.JSON.toJSONString(failures);
        saveImportLog(fileName, totalCount, successCount, failCount, operator, detail);

        log.info("批量导入需求完成，总{}条，成功{}条，失败{}条", totalCount, successCount, failCount);
        return result;
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        log.info("开始下载需求导入模板");
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("需求信息导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            List<RequirementExcelDTO> emptyList = new ArrayList<>();
            EasyExcel.write(response.getOutputStream(), RequirementExcelDTO.class)
                    .sheet("需求信息导入模板")
                    .doWrite(emptyList);

            log.info("下载需求导入模板成功");
        } catch (IOException e) {
            log.error("下载需求导入模板失败", e);
            throw new RuntimeException("下载模板失败", e);
        }
    }

    @Override
    public PageResult<RequirementPendingVO> queryMyPendingList(RequirementQueryDTO queryDTO, String productManager) {
        log.info("查询产品经理[{}]的待填写需求列表，条件：{}", productManager, queryDTO);

        LambdaQueryWrapper<Requirement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Requirement::getProductManager, productManager)
                .eq(Requirement::getStatus, 0);

        if (StringUtils.hasText(queryDTO.getReqNo())) {
            wrapper.like(Requirement::getReqNo, queryDTO.getReqNo());
        }
        if (StringUtils.hasText(queryDTO.getReqName())) {
            wrapper.like(Requirement::getReqName, queryDTO.getReqName());
        }
        if (StringUtils.hasText(queryDTO.getSystemName())) {
            wrapper.eq(Requirement::getSystemName, queryDTO.getSystemName());
        }

        wrapper.orderByDesc(Requirement::getCreateTime);

        Page<Requirement> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        IPage<Requirement> result = this.page(page, wrapper);

        List<RequirementPendingVO> records = new ArrayList<>();
        for (Requirement req : result.getRecords()) {
            RequirementPendingVO vo = new RequirementPendingVO();
            vo.setId(req.getId());
            vo.setReqNo(req.getReqNo());
            vo.setReqName(req.getReqName());
            vo.setReqDesc(req.getReqDesc());
            vo.setProductManager(req.getProductManager());
            vo.setSystemName(req.getSystemName());
            vo.setInitialWorkload(req.getInitialWorkload());
            vo.setInitialAmount(req.getInitialAmount());
            vo.setStatus(req.getStatus());
            records.add(vo);
        }

        PageResult<RequirementPendingVO> pageResult = PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), records);

        log.info("查询完成，共{}条", result.getTotal());
        return pageResult;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RequirementSubmitResultVO submitFinalWorkload(Long id, BigDecimal finalWorkload, String productManager) {
        log.info("提交最终核定工作量，id：{}，finalWorkload：{}，productManager：{}", id, finalWorkload, productManager);

        if (finalWorkload == null || finalWorkload.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "最终核定工作量必须大于等于0");
        }
        if (finalWorkload.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(400, "最终核定工作量最多保留2位小数");
        }

        Requirement requirement = this.getById(id);
        if (requirement == null) {
            throw new BusinessException(400, "需求不存在");
        }
        if (!requirement.getProductManager().equals(productManager)) {
            throw new BusinessException(403, "无权操作该需求");
        }
        if (requirement.getStatus() != 0) {
            throw new BusinessException(400, "该需求当前状态不允许提交");
        }

        BigDecimal reducedWorkload = requirement.getInitialWorkload().subtract(finalWorkload);
        requirement.setFinalWorkload(finalWorkload);
        requirement.setReducedWorkload(reducedWorkload);
        requirement.setStatus(1);
        requirement.setUpdateTime(LocalDateTime.now());
        this.updateById(requirement);

        RequirementSubmitResultVO vo = new RequirementSubmitResultVO();
        vo.setId(requirement.getId());
        vo.setReqNo(requirement.getReqNo());
        vo.setInitialWorkload(requirement.getInitialWorkload());
        vo.setFinalWorkload(requirement.getFinalWorkload());
        vo.setReducedWorkload(requirement.getReducedWorkload());
        vo.setStatus(requirement.getStatus());

        log.info("提交成功，id：{}，核减工作量：{}", id, reducedWorkload);
        return vo;
    }

    @Override
    public PageResult<RequirementPendingVO> queryRequirementList(RequirementQueryDTO queryDTO) {
        log.info("查询需求列表，条件：{}", queryDTO);

        LambdaQueryWrapper<Requirement> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getReqNo())) {
            wrapper.like(Requirement::getReqNo, queryDTO.getReqNo());
        }
        if (StringUtils.hasText(queryDTO.getReqName())) {
            wrapper.like(Requirement::getReqName, queryDTO.getReqName());
        }
        if (StringUtils.hasText(queryDTO.getProductManager())) {
            wrapper.eq(Requirement::getProductManager, queryDTO.getProductManager());
        }
        if (StringUtils.hasText(queryDTO.getSystemName())) {
            wrapper.eq(Requirement::getSystemName, queryDTO.getSystemName());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Requirement::getStatus, queryDTO.getStatus());
        }

        wrapper.orderByDesc(Requirement::getCreateTime);

        Page<Requirement> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        IPage<Requirement> result = this.page(page, wrapper);

        List<RequirementPendingVO> records = new ArrayList<>();
        for (Requirement req : result.getRecords()) {
            RequirementPendingVO vo = new RequirementPendingVO();
            vo.setId(req.getId());
            vo.setReqNo(req.getReqNo());
            vo.setReqName(req.getReqName());
            vo.setReqDesc(req.getReqDesc());
            vo.setProductManager(req.getProductManager());
            vo.setSystemName(req.getSystemName());
            vo.setInitialWorkload(req.getInitialWorkload());
            vo.setInitialAmount(req.getInitialAmount());
            vo.setFinalWorkload(req.getFinalWorkload());
            vo.setReducedWorkload(req.getReducedWorkload());
            vo.setStatus(req.getStatus());
            records.add(vo);
        }

        PageResult<RequirementPendingVO> pageResult = PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), records);

        log.info("查询完成，共{}条", result.getTotal());
        return pageResult;
    }

    @Override
    public RequirementDetailVO getRequirementDetail(Long id) {
        log.info("查询需求详情，id：{}", id);

        Requirement requirement = this.getById(id);
        if (requirement == null) {
            throw new BusinessException(400, "需求不存在");
        }

        RequirementDetailVO vo = new RequirementDetailVO();
        vo.setId(requirement.getId());
        vo.setReqNo(requirement.getReqNo());
        vo.setReqName(requirement.getReqName());
        vo.setReqDesc(requirement.getReqDesc());
        vo.setProductManager(requirement.getProductManager());
        vo.setSystemName(requirement.getSystemName());
        vo.setInitialWorkload(requirement.getInitialWorkload());
        vo.setInitialAmount(requirement.getInitialAmount());
        vo.setFinalWorkload(requirement.getFinalWorkload());
        vo.setReducedWorkload(requirement.getReducedWorkload());
        vo.setStatus(requirement.getStatus());
        vo.setCreator(requirement.getCreator());
        vo.setCreateTime(requirement.getCreateTime());
        vo.setUpdateTime(requirement.getUpdateTime());

        log.info("查询需求详情完成，id：{}", id);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRequirement(RequirementDTO dto, String operator) {
        log.info("新增需求，operator：{}", operator);

        validateRequirementDTO(dto, true);

        LambdaQueryWrapper<Requirement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Requirement::getReqNo, dto.getReqNo().trim());
        if (this.count(wrapper) > 0) {
            throw new BusinessException(400, "需求编号已存在");
        }

        Requirement requirement = new Requirement();
        requirement.setReqNo(dto.getReqNo().trim());
        requirement.setReqName(dto.getReqName().trim());
        requirement.setReqDesc(dto.getReqDesc());
        requirement.setProductManager(dto.getProductManager().trim());
        requirement.setSystemName(dto.getSystemName().trim());
        requirement.setInitialWorkload(dto.getInitialWorkload());
        requirement.setInitialAmount(dto.getInitialAmount());
        requirement.setFinalWorkload(dto.getFinalWorkload());
        requirement.setReducedWorkload(calculateReducedWorkload(dto));
        requirement.setStatus(dto.getStatus() == null ? 0 : dto.getStatus());
        requirement.setCreator(operator);
        requirement.setCreateTime(LocalDateTime.now());
        requirement.setUpdateTime(LocalDateTime.now());

        this.save(requirement);
        log.info("新增需求完成，id：{}", requirement.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRequirement(RequirementDTO dto) {
        log.info("编辑需求，id：{}", dto == null ? null : dto.getId());

        if (dto == null || dto.getId() == null) {
            throw new BusinessException(400, "需求ID不能为空");
        }

        Requirement requirement = this.getById(dto.getId());
        if (requirement == null) {
            throw new BusinessException(400, "需求不存在");
        }

        validateRequirementDTO(dto, false);

        requirement.setReqName(dto.getReqName().trim());
        requirement.setReqDesc(dto.getReqDesc());
        requirement.setProductManager(dto.getProductManager().trim());
        requirement.setSystemName(dto.getSystemName().trim());
        requirement.setInitialWorkload(dto.getInitialWorkload());
        requirement.setInitialAmount(dto.getInitialAmount());
        requirement.setFinalWorkload(dto.getFinalWorkload());
        requirement.setReducedWorkload(calculateReducedWorkload(dto));
        requirement.setStatus(dto.getStatus());
        requirement.setUpdateTime(LocalDateTime.now());

        this.updateById(requirement);
        log.info("编辑需求完成，id：{}", dto.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRequirement(Long id) {
        log.info("删除需求，id：{}", id);

        if (id == null) {
            throw new BusinessException(400, "需求ID不能为空");
        }

        Requirement requirement = this.getById(id);
        if (requirement == null) {
            throw new BusinessException(400, "需求不存在");
        }

        this.removeById(id);
        log.info("删除需求完成，id：{}", id);
    }

    private void validateRequirementDTO(RequirementDTO dto, boolean isAdd) {
        if (dto == null) {
            throw new BusinessException(400, "请求参数不能为空");
        }

        if (isAdd) {
            if (!StringUtils.hasText(dto.getReqNo())) {
                throw new BusinessException(400, "需求编号不能为空");
            }
            if (dto.getReqNo().trim().length() > 50) {
                throw new BusinessException(400, "需求编号超过50字符");
            }
        }

        if (!StringUtils.hasText(dto.getReqName())) {
            throw new BusinessException(400, "需求名称不能为空");
        }
        if (dto.getReqName().trim().length() > 200) {
            throw new BusinessException(400, "需求名称超过200字符");
        }

        if (dto.getReqDesc() != null && dto.getReqDesc().length() > 2000) {
            throw new BusinessException(400, "需求描述超过2000字符");
        }

        if (!StringUtils.hasText(dto.getProductManager())) {
            throw new BusinessException(400, "产品经理不能为空");
        }
        if (dto.getProductManager().trim().length() > 50) {
            throw new BusinessException(400, "产品经理超过50字符");
        }

        if (!StringUtils.hasText(dto.getSystemName())) {
            throw new BusinessException(400, "归属系统不能为空");
        }
        if (dto.getSystemName().trim().length() > 100) {
            throw new BusinessException(400, "归属系统超过100字符");
        }

        if (dto.getInitialWorkload() == null || dto.getInitialWorkload().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "初核工作量必须大于等于0");
        }
        if (dto.getInitialWorkload().stripTrailingZeros().scale() > 2) {
            throw new BusinessException(400, "初核工作量最多保留2位小数");
        }

        if (dto.getInitialAmount() == null || dto.getInitialAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "初核金额必须大于等于0");
        }
        if (dto.getInitialAmount().stripTrailingZeros().scale() > 2) {
            throw new BusinessException(400, "初核金额最多保留2位小数");
        }

        if (dto.getFinalWorkload() != null) {
            if (dto.getFinalWorkload().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException(400, "最终核定工作量必须大于等于0");
            }
            if (dto.getFinalWorkload().stripTrailingZeros().scale() > 2) {
                throw new BusinessException(400, "最终核定工作量最多保留2位小数");
            }
        }

        if (isAdd && dto.getStatus() == null) {
            return;
        }
        if (dto.getStatus() == null) {
            throw new BusinessException(400, "状态不能为空");
        }
        if (dto.getStatus() < 0 || dto.getStatus() > 2) {
            throw new BusinessException(400, "状态取值必须为0、1或2");
        }
    }

    private BigDecimal calculateReducedWorkload(RequirementDTO dto) {
        if (dto.getFinalWorkload() == null) {
            return null;
        }
        return dto.getInitialWorkload().subtract(dto.getFinalWorkload());
    }

    private RequirementImportFailureVO validateAndConvert(RequirementExcelDTO dto, int rowNum) {
        if (dto == null) {
            return buildFailure(rowNum, "", "数据行不能为空");
        }
        String reqNo = dto.getReqNo() == null ? "" : dto.getReqNo().trim();
        String reqName = dto.getReqName() == null ? "" : dto.getReqName().trim();
        String productManager = dto.getProductManager() == null ? "" : dto.getProductManager().trim();
        String systemName = dto.getSystemName() == null ? "" : dto.getSystemName().trim();

        if (!StringUtils.hasText(reqNo)) {
            return buildFailure(rowNum, reqNo, "需求编号不能为空");
        }
        if (reqNo.length() > 50) {
            return buildFailure(rowNum, reqNo, "需求编号超过50字符");
        }
        LambdaQueryWrapper<Requirement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Requirement::getReqNo, reqNo);
        if (this.count(wrapper) > 0) {
            return buildFailure(rowNum, reqNo, "需求编号已存在");
        }

        if (!StringUtils.hasText(reqName)) {
            return buildFailure(rowNum, reqNo, "需求名称不能为空");
        }
        if (reqName.length() > 200) {
            return buildFailure(rowNum, reqNo, "需求名称超过200字符");
        }

        if (dto.getReqDesc() != null && dto.getReqDesc().length() > 2000) {
            return buildFailure(rowNum, reqNo, "需求描述超过2000字符");
        }

        if (!StringUtils.hasText(productManager)) {
            return buildFailure(rowNum, reqNo, "产品经理不能为空");
        }
        if (productManager.length() > 50) {
            return buildFailure(rowNum, reqNo, "产品经理超过50字符");
        }

        if (!StringUtils.hasText(systemName)) {
            return buildFailure(rowNum, reqNo, "归属系统不能为空");
        }
        if (systemName.length() > 100) {
            return buildFailure(rowNum, reqNo, "归属系统超过100字符");
        }

        if (dto.getInitialWorkload() == null || dto.getInitialWorkload().compareTo(BigDecimal.ZERO) < 0) {
            return buildFailure(rowNum, reqNo, "初核工作量必须大于等于0");
        }
        if (dto.getInitialWorkload().stripTrailingZeros().scale() > 2) {
            return buildFailure(rowNum, reqNo, "初核工作量最多保留2位小数");
        }
        if (dto.getInitialAmount() == null || dto.getInitialAmount().compareTo(BigDecimal.ZERO) < 0) {
            return buildFailure(rowNum, reqNo, "初核金额必须大于等于0");
        }
        if (dto.getInitialAmount().stripTrailingZeros().scale() > 2) {
            return buildFailure(rowNum, reqNo, "初核金额最多保留2位小数");
        }

        return null;
    }

    private boolean isEmptyRow(RequirementExcelDTO dto) {
        if (dto == null) {
            return true;
        }
        return !StringUtils.hasText(dto.getReqNo())
                && !StringUtils.hasText(dto.getReqName())
                && !StringUtils.hasText(dto.getReqDesc())
                && !StringUtils.hasText(dto.getProductManager())
                && !StringUtils.hasText(dto.getSystemName())
                && dto.getInitialWorkload() == null
                && dto.getInitialAmount() == null;
    }

    private RequirementImportFailureVO buildFailure(int rowNum, String reqNo, String reason) {
        RequirementImportFailureVO failure = new RequirementImportFailureVO();
        failure.setRowIndex(rowNum);
        failure.setReqNo(reqNo);
        failure.setReason(reason);
        return failure;
    }

    private Requirement convertToEntity(RequirementExcelDTO dto, String operator) {
        Requirement requirement = new Requirement();
        requirement.setReqNo(dto.getReqNo().trim());
        requirement.setReqName(dto.getReqName().trim());
        requirement.setReqDesc(dto.getReqDesc());
        requirement.setProductManager(dto.getProductManager().trim());
        requirement.setSystemName(dto.getSystemName().trim());
        requirement.setInitialWorkload(dto.getInitialWorkload());
        requirement.setInitialAmount(dto.getInitialAmount());
        requirement.setStatus(0);
        requirement.setCreator(operator);
        requirement.setCreateTime(LocalDateTime.now());
        requirement.setUpdateTime(LocalDateTime.now());
        return requirement;
    }

    private void saveImportLog(String fileName, int totalCount, int successCount, int failCount, String operator, String detail) {
        RequirementImportLog logEntity = new RequirementImportLog();
        logEntity.setFileName(fileName);
        logEntity.setTotalCount(totalCount);
        logEntity.setSuccessCount(successCount);
        logEntity.setFailCount(failCount);
        logEntity.setOperator(operator);
        logEntity.setOperateTime(LocalDateTime.now());
        logEntity.setDetail(detail);
        requirementImportLogMapper.insert(logEntity);
    }
}
