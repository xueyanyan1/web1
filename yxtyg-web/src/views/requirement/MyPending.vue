<template>
  <div class="my-pending">
    <el-card>
      <div slot="header">
        我的待填写需求
        <span style="float: right; font-weight: normal; font-size: 14px;">
          当前用户：
          <el-input v-model="currentUser" placeholder="请输入用户名" size="mini" style="width: 160px;" @change="handleUserChange"></el-input>
        </span>
      </div>

      <el-form :inline="true" :model="queryForm" class="search-form">
        <el-form-item label="需求编号">
          <el-input v-model="queryForm.reqNo" placeholder="请输入需求编号" clearable></el-input>
        </el-form-item>
        <el-form-item label="需求名称">
          <el-input v-model="queryForm.reqName" placeholder="请输入需求名称" clearable></el-input>
        </el-form-item>
        <el-form-item label="归属系统">
          <el-input v-model="queryForm.systemName" placeholder="请输入归属系统" clearable></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleSearch">查询</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" v-loading="loading" border>
        <el-table-column prop="reqNo" label="需求编号" width="150"></el-table-column>
        <el-table-column prop="reqName" label="需求名称"></el-table-column>
        <el-table-column prop="systemName" label="归属系统" width="150"></el-table-column>
        <el-table-column prop="initialWorkload" label="初核工作量（人天）" width="140"></el-table-column>
        <el-table-column prop="initialAmount" label="初核金额（元）" width="140"></el-table-column>
        <el-table-column label="操作" width="100">
          <template slot-scope="scope">
            <el-button type="text" @click="handleFill(scope.row)">填写</el-button>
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

    <el-dialog title="填写最终核定工作量" :visible.sync="dialogVisible" width="400px">
      <el-form :model="submitForm" label-width="160px">
        <el-form-item label="需求名称">
          <span>{{ submitForm.reqName }}</span>
        </el-form-item>
        <el-form-item label="初核工作量（人天）">
          <span>{{ submitForm.initialWorkload }}</span>
        </el-form-item>
        <el-form-item label="最终核定工作量（人天）">
          <el-input-number v-model="submitForm.finalWorkload" :min="0" :precision="2" :step="0.5"></el-input-number>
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
import { getMyPendingList, submitFinalWorkload } from '@/api/requirement'

export default {
  name: 'MyPending',
  data() {
    return {
      loading: false,
      submitting: false,
      currentUser: localStorage.getItem('currentUser') || '产品经理',
      total: 0,
      tableData: [],
      queryForm: {
        reqNo: '',
        reqName: '',
        systemName: '',
        current: 1,
        size: 10
      },
      dialogVisible: false,
      submitForm: {
        id: null,
        reqName: '',
        initialWorkload: null,
        finalWorkload: 0
      }
    }
  },
  created() {
    localStorage.setItem('currentUser', this.currentUser)
    this.fetchList()
  },
  methods: {
    handleUserChange(val) {
      this.currentUser = val
      localStorage.setItem('currentUser', val)
      this.fetchList()
    },
    fetchList() {
      this.loading = true
      getMyPendingList(this.queryForm).then(res => {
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
        systemName: '',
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
    handleFill(row) {
      this.submitForm = {
        id: row.id,
        reqName: row.reqName,
        initialWorkload: row.initialWorkload,
        finalWorkload: 0
      }
      this.dialogVisible = true
    },
    handleSubmit() {
      if (this.submitForm.finalWorkload === null || this.submitForm.finalWorkload === '') {
        this.$message.warning('请填写最终核定工作量')
        return
      }
      this.submitting = true
      submitFinalWorkload({
        id: this.submitForm.id,
        finalWorkload: this.submitForm.finalWorkload
      }).then(res => {
        if (res.code === 200) {
          this.$message.success('提交成功')
          this.dialogVisible = false
          this.fetchList()
        }
      }).catch(err => {
        this.$message.error('提交失败：' + (err.message || '未知错误'))
      }).finally(() => {
        this.submitting = false
      })
    }
  }
}
</script>

<style scoped>
.my-pending {
  padding: 20px;
}
.search-form {
  margin-bottom: 20px;
}
</style>
