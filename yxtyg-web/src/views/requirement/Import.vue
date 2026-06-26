<template>
  <div class="requirement-import">
    <el-card class="box-card">
      <div slot="header" class="clearfix">
        <span>需求批量导入</span>
      </div>

      <div class="actions">
        <el-button type="primary" icon="el-icon-download" @click="handleDownloadTemplate">
          下载导入模板
        </el-button>
      </div>

      <el-divider></el-divider>

      <el-upload
        ref="upload"
        class="upload-demo"
        drag
        action="#"
        :auto-upload="false"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        :before-upload="handleBeforeUpload"
        :limit="1"
        accept=".xlsx"
      >
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
        <div class="el-upload__tip" slot="tip">仅支持 .xlsx 格式，单个文件不超过 10MB，单次不超过 5000 行数据</div>
      </el-upload>

      <div class="submit-actions">
        <el-button type="success" icon="el-icon-upload2" :disabled="!selectedFile" @click="handleImport">
          开始导入
        </el-button>
      </div>

      <el-divider v-if="result"></el-divider>

      <div v-if="result" class="result-section">
        <el-descriptions title="导入结果" :column="3" border>
          <el-descriptions-item label="总条数">{{ result.totalCount }}</el-descriptions-item>
          <el-descriptions-item label="成功条数">
            <span style="color: #67C23A">{{ result.successCount }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="失败条数">
            <span style="color: #F56C6C">{{ result.failCount }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <el-table
          v-if="result.failures && result.failures.length > 0"
          :data="result.failures"
          style="width: 100%; margin-top: 20px"
          border
        >
          <el-table-column prop="rowIndex" label="行号" width="80"></el-table-column>
          <el-table-column prop="reqNo" label="需求编号" width="150"></el-table-column>
          <el-table-column prop="reason" label="失败原因"></el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script>
import { importRequirements } from '@/api/requirement'

export default {
  name: 'RequirementImport',
  data() {
    return {
      selectedFile: null,
      result: null
    }
  },
  methods: {
    handleDownloadTemplate() {
      const link = document.createElement('a')
      link.href = '/api/requirement/template'
      link.download = '需求信息导入模板.xlsx'
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
    },
    validateFileSize(file) {
      const maxSize = 10 * 1024 * 1024
      if (file.size > maxSize) {
        this.$message.error('上传文件大小不能超过10MB')
        return false
      }
      return true
    },
    handleBeforeUpload(file) {
      return this.validateFileSize(file)
    },
    handleFileChange(file) {
      if (!this.validateFileSize(file.raw)) {
        this.$refs.upload.clearFiles()
        this.selectedFile = null
        this.result = null
        return
      }
      this.selectedFile = file.raw
      this.result = null
    },
    handleFileRemove() {
      this.selectedFile = null
      this.result = null
    },
    handleImport() {
      if (!this.selectedFile) {
        this.$message.warning('请先选择文件')
        return
      }
      importRequirements(this.selectedFile).then(res => {
        if (res.code === 200) {
          this.result = res.data
          this.$message.success(res.message || '导入完成')
        } else {
          this.$message.error(res.message || '导入失败')
        }
      }).catch(err => {
        this.$message.error('导入失败：' + (err.message || '未知错误'))
      })
    }
  }
}
</script>

<style scoped>
.requirement-import {
  padding: 20px;
}
.actions {
  margin-bottom: 20px;
}
.submit-actions {
  margin-top: 20px;
  text-align: center;
}
.result-section {
  margin-top: 20px;
}
</style>
