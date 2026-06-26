<template>
  <div class="requirement-management">
    <el-card>
      <div slot="header">
        需求信息管理
      </div>

      <el-form :inline="true" :model="queryForm" class="search-form">
        <el-form-item label="需求编号">
          <el-input v-model="queryForm.reqNo" placeholder="请输入需求编号" clearable></el-input>
        </el-form-item>
        <el-form-item label="需求名称">
          <el-input v-model="queryForm.reqName" placeholder="请输入需求名称" clearable></el-input>
        </el-form-item>
        <el-form-item label="产品经理">
          <el-input v-model="queryForm.productManager" placeholder="请输入产品经理" clearable></el-input>
        </el-form-item>
        <el-form-item label="归属系统">
          <el-input v-model="queryForm.systemName" placeholder="请输入归属系统" clearable></el-input>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="请选择状态" clearable style="width: 140px;">
            <el-option label="待填写" :value="0"></el-option>
            <el-option label="已填写" :value="1"></el-option>
            <el-option label="已核定" :value="2"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleSearch">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <div class="actions">
        <el-button type="primary" icon="el-icon-plus" @click="handleAdd">新增</el-button>
      </div>

      <el-table :data="tableData" v-loading="loading" border>
        <el-table-column prop="reqNo" label="需求编号" width="150"></el-table-column>
        <el-table-column prop="reqName" label="需求名称"></el-table-column>
        <el-table-column prop="productManager" label="产品经理" width="120"></el-table-column>
        <el-table-column prop="systemName" label="归属系统" width="150"></el-table-column>
        <el-table-column prop="initialWorkload" label="初核工作量（人天）" width="140"></el-table-column>
        <el-table-column prop="finalWorkload" label="最终核定工作量（人天）" width="150"></el-table-column>
        <el-table-column prop="reducedWorkload" label="核减工作量（人天）" width="140"></el-table-column>
        <el-table-column label="状态" width="100">
          <template slot-scope="scope">
            {{ formatStatus(scope.row.status) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template slot-scope="scope">
            <el-button type="text" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button type="text" style="color: #F56C6C;" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        style="margin-top: 20px; text-align: right"
        background
        layout="total, sizes, prev, pager, next"
        :current-page="queryForm.current"
        :page-size="queryForm.size"
        :total="total"
        @current-change="handleCurrentChange"
        @size-change="handleSizeChange"
      ></el-pagination>
    </el-card>

    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="560px" :close-on-click-modal="false">
      <el-form :model="dialogForm" :rules="rules" ref="dialogForm" label-width="160px">
        <el-form-item label="需求编号" prop="reqNo">
          <el-input v-model="dialogForm.reqNo" placeholder="请输入需求编号" :disabled="isEdit" maxlength="50"></el-input>
        </el-form-item>
        <el-form-item label="需求名称" prop="reqName">
          <el-input v-model="dialogForm.reqName" placeholder="请输入需求名称" maxlength="200"></el-input>
        </el-form-item>
        <el-form-item label="需求描述" prop="reqDesc">
          <el-input v-model="dialogForm.reqDesc" type="textarea" :rows="3" placeholder="请输入需求描述"></el-input>
        </el-form-item>
        <el-form-item label="产品经理" prop="productManager">
          <el-input v-model="dialogForm.productManager" placeholder="请输入产品经理" maxlength="50"></el-input>
        </el-form-item>
        <el-form-item label="归属系统" prop="systemName">
          <el-input v-model="dialogForm.systemName" placeholder="请输入归属系统" maxlength="100"></el-input>
        </el-form-item>
        <el-form-item label="初核工作量（人天）" prop="initialWorkload">
          <el-input-number v-model="dialogForm.initialWorkload" :min="0" :precision="2" :step="0.5" style="width: 100%;"></el-input-number>
        </el-form-item>
        <el-form-item label="初核金额（元）" prop="initialAmount">
          <el-input-number v-model="dialogForm.initialAmount" :min="0" :precision="2" :step="100" style="width: 100%;"></el-input-number>
        </el-form-item>
        <el-form-item label="最终核定工作量（人天）" prop="finalWorkload">
          <el-input-number v-model="dialogForm.finalWorkload" :min="0" :precision="2" :step="0.5" style="width: 100%;"></el-input-number>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="dialogForm.status" placeholder="请选择状态" style="width: 100%;">
            <el-option label="待填写" :value="0"></el-option>
            <el-option label="已填写" :value="1"></el-option>
            <el-option label="已核定" :value="2"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="核减工作量（人天）">
          <span>{{ reducedWorkload }}</span>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">提交</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  getRequirementList,
  getRequirementDetail,
  addRequirement,
  updateRequirement,
  deleteRequirement
} from '@/api/requirement'

export default {
  name: 'RequirementManagement',
  data() {
    return {
      loading: false,
      submitting: false,
      total: 0,
      tableData: [],
      queryForm: {
        reqNo: '',
        reqName: '',
        productManager: '',
        systemName: '',
        status: '',
        current: 1,
        size: 10
      },
      dialogVisible: false,
      isEdit: false,
      dialogForm: {
        id: null,
        reqNo: '',
        reqName: '',
        reqDesc: '',
        productManager: '',
        systemName: '',
        initialWorkload: undefined,
        initialAmount: undefined,
        finalWorkload: undefined,
        status: 0
      },
      rules: {
        reqNo: [
          { required: true, message: '请输入需求编号', trigger: 'blur' },
          { max: 50, message: '长度不超过 50 个字符', trigger: 'blur' }
        ],
        reqName: [
          { required: true, message: '请输入需求名称', trigger: 'blur' },
          { max: 200, message: '长度不超过 200 个字符', trigger: 'blur' }
        ],
        productManager: [
          { required: true, message: '请输入产品经理', trigger: 'blur' },
          { max: 50, message: '长度不超过 50 个字符', trigger: 'blur' }
        ],
        systemName: [
          { required: true, message: '请输入归属系统', trigger: 'blur' },
          { max: 100, message: '长度不超过 100 个字符', trigger: 'blur' }
        ],
        initialWorkload: [
          { required: true, message: '请输入初核工作量', trigger: 'change' }
        ],
        initialAmount: [
          { required: true, message: '请输入初核金额', trigger: 'change' }
        ],
        status: [
          { required: true, message: '请选择状态', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    dialogTitle() {
      return this.isEdit ? '编辑需求信息' : '新增需求信息'
    },
    reducedWorkload() {
      const initial = Number(this.dialogForm.initialWorkload)
      const finalWl = Number(this.dialogForm.finalWorkload)
      if (isNaN(initial) || isNaN(finalWl)) {
        return ''
      }
      return (initial - finalWl).toFixed(2)
    }
  },
  created() {
    this.fetchList()
  },
  methods: {
    formatStatus(status) {
      const map = { 0: '待填写', 1: '已填写', 2: '已核定' }
      return map[status] || status
    },
    fetchList() {
      this.loading = true
      getRequirementList(this.queryForm).then(res => {
        if (res.code === 200) {
          this.tableData = res.data.records
          this.total = res.data.total
        }
      }).finally(() => {
        this.loading = false
      })
    },
    handleSearch() {
      this.queryForm.current = 1
      this.fetchList()
    },
    handleReset() {
      this.queryForm = {
        reqNo: '',
        reqName: '',
        productManager: '',
        systemName: '',
        status: '',
        current: 1,
        size: 10
      }
      this.fetchList()
    },
    handleCurrentChange(val) {
      this.queryForm.current = val
      this.fetchList()
    },
    handleSizeChange(val) {
      this.queryForm.size = val
      this.queryForm.current = 1
      this.fetchList()
    },
    resetDialogForm() {
      this.dialogForm = {
        id: null,
        reqNo: '',
        reqName: '',
        reqDesc: '',
        productManager: '',
        systemName: '',
        initialWorkload: undefined,
        initialAmount: undefined,
        finalWorkload: undefined,
        status: 0
      }
    },
    handleAdd() {
      this.isEdit = false
      this.resetDialogForm()
      this.dialogVisible = true
      this.$nextTick(() => {
        this.$refs.dialogForm && this.$refs.dialogForm.clearValidate()
      })
    },
    handleEdit(row) {
      this.isEdit = true
      getRequirementDetail(row.id).then(res => {
        if (res.code === 200) {
          this.dialogForm = { ...res.data }
          // 确保数值类型字段为 Number 或 undefined，便于输入组件识别
          this.dialogForm.initialWorkload = this.dialogForm.initialWorkload !== null && this.dialogForm.initialWorkload !== undefined ? Number(this.dialogForm.initialWorkload) : undefined
          this.dialogForm.initialAmount = this.dialogForm.initialAmount !== null && this.dialogForm.initialAmount !== undefined ? Number(this.dialogForm.initialAmount) : undefined
          this.dialogForm.finalWorkload = this.dialogForm.finalWorkload !== null && this.dialogForm.finalWorkload !== undefined ? Number(this.dialogForm.finalWorkload) : undefined
          this.dialogVisible = true
          this.$nextTick(() => {
            this.$refs.dialogForm && this.$refs.dialogForm.clearValidate()
          })
        }
      })
    },
    handleDelete(row) {
      this.$confirm(`确认删除需求「${row.reqNo}」吗？删除后不可恢复。`, '提示', {
        confirmButtonText: '确认',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        deleteRequirement(row.id).then(res => {
          if (res.code === 200) {
            this.$message.success('删除成功')
            this.fetchList()
          }
        })
      }).catch(() => {})
    },
    handleSubmit() {
      this.$refs.dialogForm.validate(valid => {
        if (!valid) {
          return
        }
        this.submitting = true
        const data = { ...this.dialogForm }
        // 后端会根据初核和最终核定重新计算核减工作量
        const request = this.isEdit ? updateRequirement(data) : addRequirement(data)
        request.then(res => {
          if (res.code === 200) {
            this.$message.success(this.isEdit ? '修改成功' : '新增成功')
            this.dialogVisible = false
            this.fetchList()
          }
        }).catch(err => {
          this.$message.error('提交失败：' + (err.message || '未知错误'))
        }).finally(() => {
          this.submitting = false
        })
      })
    }
  }
}
</script>

<style scoped>
.requirement-management {
  padding: 20px;
}
.search-form {
  margin-bottom: 20px;
}
.actions {
  margin-bottom: 20px;
}
</style>
