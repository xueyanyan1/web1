package com.jscm.yxtyg.controller;

import com.alibaba.excel.EasyExcel;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.common.Result;
import com.jscm.yxtyg.dto.RequirementDTO;
import com.jscm.yxtyg.dto.RequirementExcelDTO;
import com.jscm.yxtyg.dto.RequirementQueryDTO;
import com.jscm.yxtyg.service.RequirementService;
import com.jscm.yxtyg.vo.RequirementDetailVO;
import com.jscm.yxtyg.vo.RequirementImportResultVO;
import com.jscm.yxtyg.vo.RequirementPendingVO;
import com.jscm.yxtyg.vo.RequirementSubmitResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 需求信息控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/requirement")
public class RequirementController {

    @Autowired
    private RequirementService requirementService;

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    // TODO: replace with real RBAC once authentication is available
    private String getOperator(HttpServletRequest request) {
        String operator = request.getHeader("X-User-Name");
        if (!StringUtils.hasText(operator)) {
            return "系统管理员";
        }
        // 前端对中文用户名进行 URL 编码后传入请求头，后端解码还原
        try {
            return URLDecoder.decode(operator, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            log.warn("解析 X-User-Name 失败，使用原始值：{}", operator);
            return operator;
        }
    }

    /**
     * 下载需求导入模板
     */
    @GetMapping("/template")
    public void downloadTemplate(HttpServletRequest request, HttpServletResponse response) {
        log.info("收到下载需求导入模板请求");
        requirementService.downloadTemplate(response);
    }

    /**
     * 批量导入需求
     */
    @PostMapping("/import")
    public Result<RequirementImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                                         HttpServletRequest request) {
        log.info("收到批量导入需求请求，文件名：{}", file.getOriginalFilename());

        if (file.isEmpty()) {
            return Result.error(400, "上传文件不能为空");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            return Result.error(400, "上传文件大小不能超过10MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".xlsx")) {
            return Result.error(400, "仅支持 .xlsx 格式的文件");
        }

        try {
            List<RequirementExcelDTO> list = EasyExcel.read(file.getInputStream())
                    .head(RequirementExcelDTO.class)
                    .sheet()
                    .doReadSync();

            if (list.size() > 5000) {
                return Result.error(400, "单次导入最多支持 5000 行数据");
            }

            RequirementImportResultVO result = requirementService.importRequirements(
                    list, file.getOriginalFilename(), getOperator(request));
            log.info("批量导入需求完成：总{}条，成功{}条，失败{}条",
                    result.getTotalCount(), result.getSuccessCount(), result.getFailCount());
            return Result.success("导入完成", result);
        } catch (Exception e) {
            log.error("批量导入需求失败", e);
            return Result.error(500, "导入失败：" + e.getMessage());
        }
    }

    /**
     * 查询我的待填写需求列表
     */
    @GetMapping("/my-pending-list")
    public Result<PageResult<RequirementPendingVO>> myPendingList(RequirementQueryDTO queryDTO,
                                                                  HttpServletRequest request) {
        log.info("收到查询我的待填写需求请求，条件：{}", queryDTO);
        String productManager = getOperator(request);
        return Result.success(requirementService.queryMyPendingList(queryDTO, productManager));
    }

    /**
     * 提交最终核定工作量
     */
    @PostMapping("/submit-final-workload")
    public Result<RequirementSubmitResultVO> submitFinalWorkload(@RequestBody Map<String, Object> params,
                                                                 HttpServletRequest request) {
        log.info("收到提交最终核定工作量请求：{}", params);
        Long id = Long.valueOf(params.get("id").toString());
        BigDecimal finalWorkload = new BigDecimal(params.get("finalWorkload").toString());
        String productManager = getOperator(request);
        return Result.success(requirementService.submitFinalWorkload(id, finalWorkload, productManager));
    }

    /**
     * 分页查询需求列表
     */
    @GetMapping("/list")
    public Result<PageResult<RequirementPendingVO>> list(RequirementQueryDTO queryDTO,
                                                         HttpServletRequest request) {
        log.info("收到查询需求列表请求，条件：{}", queryDTO);
        try {
            return Result.success(requirementService.queryRequirementList(queryDTO));
        } catch (Exception e) {
            log.error("查询需求列表失败", e);
            return Result.error(500, "查询失败：" + e.getMessage());
        }
    }

    /**
     * 查询需求详情
     */
    @GetMapping("/detail/{id}")
    public Result<RequirementDetailVO> detail(@PathVariable Long id) {
        log.info("收到查询需求详情请求，id：{}", id);
        try {
            return Result.success(requirementService.getRequirementDetail(id));
        } catch (Exception e) {
            log.error("查询需求详情失败，id：{}", id, e);
            return Result.error(500, "查询失败：" + e.getMessage());
        }
    }

    /**
     * 新增需求
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody RequirementDTO dto,
                            HttpServletRequest request) {
        log.info("收到新增需求请求：{}", dto);
        try {
            requirementService.addRequirement(dto, getOperator(request));
            return Result.success("新增成功", null);
        } catch (Exception e) {
            log.error("新增需求失败：{}", dto, e);
            return Result.error(500, "新增失败：" + e.getMessage());
        }
    }

    /**
     * 编辑需求
     */
    @PostMapping("/update")
    public Result<Void> update(@RequestBody RequirementDTO dto) {
        log.info("收到编辑需求请求：{}", dto);
        try {
            requirementService.updateRequirement(dto);
            return Result.success("更新成功", null);
        } catch (Exception e) {
            log.error("编辑需求失败：{}", dto, e);
            return Result.error(500, "更新失败：" + e.getMessage());
        }
    }

    /**
     * 删除需求
     */
    @PostMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("收到删除需求请求，id：{}", id);
        try {
            requirementService.deleteRequirement(id);
            return Result.success("删除成功", null);
        } catch (Exception e) {
            log.error("删除需求失败，id：{}", id, e);
            return Result.error(500, "删除失败：" + e.getMessage());
        }
    }
}
