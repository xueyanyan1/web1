package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.dto.RequirementDTO;
import com.jscm.yxtyg.dto.RequirementExcelDTO;
import com.jscm.yxtyg.entity.Requirement;
import com.jscm.yxtyg.mapper.RequirementImportLogMapper;
import com.jscm.yxtyg.mapper.RequirementMapper;
import com.jscm.yxtyg.vo.RequirementDetailVO;
import com.jscm.yxtyg.vo.RequirementImportResultVO;
import com.jscm.yxtyg.vo.RequirementSubmitResultVO;
import com.jscm.yxtyg.exception.BusinessException;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.dao.DataIntegrityViolationException;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class RequirementServiceImplTest {

    @Mock
    private RequirementMapper requirementMapper;

    @Mock
    private RequirementImportLogMapper requirementImportLogMapper;

    @Mock
    private RequirementImportRowService requirementImportRowService;

    @InjectMocks
    private RequirementServiceImpl requirementService;

    @BeforeEach
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(requirementService, requirementMapper);

        Field entityClassField = ServiceImpl.class.getDeclaredField("entityClass");
        entityClassField.setAccessible(true);
        entityClassField.set(requirementService, Requirement.class);

        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new Configuration(), ""), Requirement.class);
    }

    @Test
    public void testImportEmptyList() {
        RequirementImportResultVO result = requirementService.importRequirements(new ArrayList<>(), "test.xlsx", "admin");
        assertEquals(0, result.getTotalCount());
        assertEquals(0, result.getSuccessCount());
        assertEquals(0, result.getFailCount());
        verify(requirementImportLogMapper, times(1)).insert(any());
    }

    @Test
    public void testImportSingleSuccess() {
        List<RequirementExcelDTO> list = new ArrayList<>();
        RequirementExcelDTO dto = new RequirementExcelDTO();
        dto.setReqNo("REQ-001");
        dto.setReqName("测试需求");
        dto.setProductManager("张三");
        dto.setSystemName("测试系统");
        dto.setInitialWorkload(new BigDecimal("5.0"));
        dto.setInitialAmount(new BigDecimal("5000.00"));
        list.add(dto);

        when(requirementMapper.selectCount(any())).thenReturn(0L);

        RequirementImportResultVO result = requirementService.importRequirements(list, "test.xlsx", "admin");
        assertEquals(1, result.getTotalCount());
        assertEquals(1, result.getSuccessCount());
        assertEquals(0, result.getFailCount());
        verify(requirementImportRowService, times(1)).save(any(Requirement.class));
    }

    @Test
    public void testImportDuplicateReqNo() {
        List<RequirementExcelDTO> list = new ArrayList<>();
        RequirementExcelDTO dto1 = new RequirementExcelDTO();
        dto1.setReqNo("REQ-001");
        dto1.setReqName("需求1");
        dto1.setProductManager("张三");
        dto1.setSystemName("系统A");
        dto1.setInitialWorkload(new BigDecimal("1"));
        dto1.setInitialAmount(new BigDecimal("1000"));

        RequirementExcelDTO dto2 = new RequirementExcelDTO();
        dto2.setReqNo("REQ-001");
        dto2.setReqName("需求2");
        dto2.setProductManager("李四");
        dto2.setSystemName("系统B");
        dto2.setInitialWorkload(new BigDecimal("2"));
        dto2.setInitialAmount(new BigDecimal("2000"));

        list.add(dto1);
        list.add(dto2);

        when(requirementMapper.selectCount(any())).thenReturn(0L);

        RequirementImportResultVO result = requirementService.importRequirements(list, "test.xlsx", "admin");
        assertEquals(2, result.getTotalCount());
        assertEquals(1, result.getSuccessCount());
        assertEquals(1, result.getFailCount());
        assertEquals("文件内需求编号重复", result.getFailures().get(0).getReason());
    }

    @Test
    public void testImportDuplicateReqNoWhenFirstFailsFieldValidation() {
        List<RequirementExcelDTO> list = new ArrayList<>();
        RequirementExcelDTO dto1 = new RequirementExcelDTO();
        dto1.setReqNo("REQ-001");
        dto1.setReqName("");
        dto1.setProductManager("张三");
        dto1.setSystemName("系统A");
        dto1.setInitialWorkload(new BigDecimal("1"));
        dto1.setInitialAmount(new BigDecimal("1000"));

        RequirementExcelDTO dto2 = new RequirementExcelDTO();
        dto2.setReqNo("REQ-001");
        dto2.setReqName("需求2");
        dto2.setProductManager("李四");
        dto2.setSystemName("系统B");
        dto2.setInitialWorkload(new BigDecimal("2"));
        dto2.setInitialAmount(new BigDecimal("2000"));

        list.add(dto1);
        list.add(dto2);

        when(requirementMapper.selectCount(any())).thenReturn(0L);

        RequirementImportResultVO result = requirementService.importRequirements(list, "test.xlsx", "admin");
        assertEquals(2, result.getTotalCount());
        assertEquals(0, result.getSuccessCount());
        assertEquals(2, result.getFailCount());
        assertEquals("需求名称不能为空", result.getFailures().get(0).getReason());
        assertEquals("文件内需求编号重复", result.getFailures().get(1).getReason());
    }

    @Test
    public void testImportDbDuplicateReqNo() {
        List<RequirementExcelDTO> list = new ArrayList<>();
        RequirementExcelDTO dto = new RequirementExcelDTO();
        dto.setReqNo("REQ-001");
        dto.setReqName("需求1");
        dto.setProductManager("张三");
        dto.setSystemName("系统A");
        dto.setInitialWorkload(new BigDecimal("1"));
        dto.setInitialAmount(new BigDecimal("1000"));
        list.add(dto);

        when(requirementMapper.selectCount(any())).thenReturn(0L);
        doThrow(new DataIntegrityViolationException("Duplicate entry")).when(requirementImportRowService).save(any(Requirement.class));

        RequirementImportResultVO result = requirementService.importRequirements(list, "test.xlsx", "admin");
        assertEquals(1, result.getTotalCount());
        assertEquals(0, result.getSuccessCount());
        assertEquals(1, result.getFailCount());
        assertEquals("需求编号已存在", result.getFailures().get(0).getReason());
    }

    @Test
    public void testSubmitFinalWorkloadSuccess() {
        Requirement req = new Requirement();
        req.setId(1L);
        req.setReqNo("REQ-001");
        req.setReqName("测试");
        req.setProductManager("张三");
        req.setInitialWorkload(new BigDecimal("5.0"));
        req.setStatus(0);

        when(requirementMapper.selectById(1L)).thenReturn(req);
        when(requirementMapper.updateById(any(Requirement.class))).thenReturn(1);

        RequirementSubmitResultVO result = requirementService.submitFinalWorkload(1L, new BigDecimal("4.5"), "张三");
        assertEquals(new BigDecimal("0.5"), result.getReducedWorkload());
        assertEquals(Integer.valueOf(1), result.getStatus());
    }

    @Test
    public void testSubmitFinalWorkloadNotOwner() {
        Requirement req = new Requirement();
        req.setId(1L);
        req.setProductManager("李四");
        req.setStatus(0);

        when(requirementMapper.selectById(1L)).thenReturn(req);

        assertThrows(BusinessException.class, () -> {
            requirementService.submitFinalWorkload(1L, new BigDecimal("3.0"), "张三");
        });
    }

    @Test
    public void testSubmitFinalWorkloadNegative() {
        assertThrows(BusinessException.class, () -> {
            requirementService.submitFinalWorkload(1L, new BigDecimal("-1"), "张三");
        });
    }

    @Test
    public void testSubmitFinalWorkloadTooManyDecimals() {
        assertThrows(BusinessException.class, () -> {
            requirementService.submitFinalWorkload(1L, new BigDecimal("1.234"), "张三");
        });
    }

    @Test
    public void testSubmitFinalWorkloadNotFound() {
        when(requirementMapper.selectById(1L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> {
            requirementService.submitFinalWorkload(1L, new BigDecimal("3.0"), "张三");
        });
    }

    @Test
    public void testSubmitFinalWorkloadStatusNotPending() {
        Requirement req = new Requirement();
        req.setId(1L);
        req.setProductManager("张三");
        req.setStatus(1);

        when(requirementMapper.selectById(1L)).thenReturn(req);

        assertThrows(BusinessException.class, () -> {
            requirementService.submitFinalWorkload(1L, new BigDecimal("3.0"), "张三");
        });
    }

    @Test
    public void testAddRequirementSuccess() {
        RequirementDTO dto = buildValidRequirementDTO();
        when(requirementMapper.selectCount(any())).thenReturn(0L);

        requirementService.addRequirement(dto, "admin");

        verify(requirementMapper, times(1)).insert(any(Requirement.class));
    }

    @Test
    public void testAddRequirementDuplicateReqNo() {
        RequirementDTO dto = buildValidRequirementDTO();
        when(requirementMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class, () -> {
            requirementService.addRequirement(dto, "admin");
        });
        assertEquals("需求编号已存在", ex.getMessage());
    }

    @Test
    public void testAddRequirementInvalidInitialWorkload() {
        RequirementDTO dto = buildValidRequirementDTO();
        dto.setInitialWorkload(new BigDecimal("-1"));

        BusinessException ex = assertThrows(BusinessException.class, () -> {
            requirementService.addRequirement(dto, "admin");
        });
        assertEquals("初核工作量必须大于等于0", ex.getMessage());
    }

    @Test
    public void testUpdateRequirementSuccess() {
        Requirement req = new Requirement();
        req.setId(1L);
        req.setReqNo("REQ-001");
        req.setReqName("旧名称");
        req.setProductManager("张三");
        req.setSystemName("旧系统");
        req.setInitialWorkload(new BigDecimal("10.0"));
        req.setInitialAmount(new BigDecimal("10000.00"));
        req.setFinalWorkload(new BigDecimal("5.0"));
        req.setReducedWorkload(new BigDecimal("5.0"));
        req.setStatus(0);

        when(requirementMapper.selectById(1L)).thenReturn(req);
        when(requirementMapper.updateById(any(Requirement.class))).thenReturn(1);

        RequirementDTO dto = buildValidRequirementDTO();
        dto.setId(1L);
        dto.setReqName("新名称");
        dto.setInitialWorkload(new BigDecimal("8.0"));
        dto.setFinalWorkload(new BigDecimal("3.0"));
        dto.setStatus(0);

        requirementService.updateRequirement(dto);

        verify(requirementMapper, times(1)).updateById(any(Requirement.class));
        ArgumentCaptor<Requirement> captor = ArgumentCaptor.forClass(Requirement.class);
        verify(requirementMapper).updateById(captor.capture());
        Requirement updated = captor.getValue();
        assertEquals(new BigDecimal("5.0"), updated.getReducedWorkload());
        assertEquals("新名称", updated.getReqName());
        assertEquals(new BigDecimal("8.0"), updated.getInitialWorkload());
    }

    @Test
    public void testUpdateRequirementNotFound() {
        when(requirementMapper.selectById(1L)).thenReturn(null);

        RequirementDTO dto = buildValidRequirementDTO();
        dto.setId(1L);

        BusinessException ex = assertThrows(BusinessException.class, () -> {
            requirementService.updateRequirement(dto);
        });
        assertEquals("需求不存在", ex.getMessage());
    }

    @Test
    public void testDeleteRequirementSuccess() {
        Requirement req = new Requirement();
        req.setId(1L);
        req.setReqNo("REQ-001");

        when(requirementMapper.selectById(1L)).thenReturn(req);
        when(requirementMapper.deleteById(1L)).thenReturn(1);

        requirementService.deleteRequirement(1L);

        verify(requirementMapper, times(1)).deleteById(1L);
    }

    @Test
    public void testDeleteRequirementNotFound() {
        when(requirementMapper.selectById(1L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> {
            requirementService.deleteRequirement(1L);
        });
        assertEquals("需求不存在", ex.getMessage());
    }

    @Test
    public void testGetRequirementDetailSuccess() {
        Requirement req = new Requirement();
        req.setId(1L);
        req.setReqNo("REQ-001");
        req.setReqName("测试需求");
        req.setProductManager("张三");
        req.setSystemName("测试系统");
        req.setInitialWorkload(new BigDecimal("5.0"));
        req.setInitialAmount(new BigDecimal("5000.00"));
        req.setStatus(0);

        when(requirementMapper.selectById(1L)).thenReturn(req);

        RequirementDetailVO detail = requirementService.getRequirementDetail(1L);

        assertNotNull(detail);
        assertEquals("REQ-001", detail.getReqNo());
        assertEquals("测试需求", detail.getReqName());
        assertEquals(new BigDecimal("5.0"), detail.getInitialWorkload());
    }

    @Test
    public void testGetRequirementDetailNotFound() {
        when(requirementMapper.selectById(1L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> {
            requirementService.getRequirementDetail(1L);
        });
        assertEquals("需求不存在", ex.getMessage());
    }

    private RequirementDTO buildValidRequirementDTO() {
        RequirementDTO dto = new RequirementDTO();
        dto.setReqNo("REQ-001");
        dto.setReqName("测试需求");
        dto.setProductManager("张三");
        dto.setSystemName("测试系统");
        dto.setInitialWorkload(new BigDecimal("5.0"));
        dto.setInitialAmount(new BigDecimal("5000.00"));
        dto.setStatus(0);
        return dto;
    }
}
