<template>
  <div class="page">
    <h2>题库管理</h2>
    <div class="filter-bar">
      <el-select v-model="filter.directionId" placeholder="选择岗位方向" clearable @change="loadList">
        <el-option v-for="item in directionList" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="filter.difficulty" placeholder="难度筛选" clearable @change="loadList">
        <el-option label="简单" :value="1" />
        <el-option label="中等" :value="2" />
        <el-option label="困难" :value="3" />
      </el-select>
      <el-input
        v-model="filter.keyword"
        placeholder="搜索题干"
        clearable
        style="width: 200px; margin-left: 10px"
        @keyup.enter="loadList"
        @clear="loadList"
      />
      <el-button type="primary" style="margin-left:10px;background:#e67722;border-color:#e67722" @click="openEditModal()">新增题目</el-button>
      <el-button style="margin-left:8px" @click="openImportModal">批量导入</el-button>
      <el-button style="margin-left:8px" @click="openDirectionModal">新增岗位方向</el-button>
    </div>

    <el-table :data="tableData" border v-loading="loading" style="margin-top:15px">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="directionName" label="岗位方向" />
      <el-table-column prop="category" label="分类" />
      <el-table-column prop="difficulty" label="难度" />
      <el-table-column prop="content" label="题干" />
      <el-table-column label="操作" width="180">
        <template #default="scope">
          <el-button size="small" @click="openEditModal(scope.row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDel(scope.row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      :total="pageTotal"
      v-model:current-page="filter.pageNum"
      v-model:page-size="filter.pageSize"
      layout="total, sizes, prev, pager, next, jumper"
      @change="loadList"
      style="margin-top:12px"
    />

    <el-dialog v-model="dialogVisible" title="题目编辑" width="600px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="岗位方向">
          <el-select v-model="editForm.directionId" style="width:100%">
            <el-option v-for="d in directionList" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="editForm.category" />
        </el-form-item>
        <el-form-item label="难度">
          <el-input-number v-model="editForm.difficulty" :min="1" :max="3" />
        </el-form-item>
        <el-form-item label="题干">
          <el-input v-model="editForm.content" type="textarea" />
        </el-form-item>
        <el-form-item label="参考答案">
          <el-input v-model="editForm.referenceAnswer" type="textarea" />
        </el-form-item>
        <el-form-item label="评分要点">
          <el-input v-model="editForm.scorePoints" placeholder="关键词,关键词" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="directionDialogVisible" title="新增岗位方向" width="480px">
      <el-form :model="directionForm" label-width="90px">
        <el-form-item label="方向名称" required>
          <el-input v-model="directionForm.name" maxlength="50" show-word-limit placeholder="例如：前端开发" />
        </el-form-item>
        <el-form-item label="方向描述">
          <el-input v-model="directionForm.description" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
        <el-form-item label="默认轮次">
          <el-input-number v-model="directionForm.roundCount" :min="1" :max="5" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="directionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="directionSaving" @click="submitDirection">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importVisible" title="批量导入题目" width="620px" @closed="resetImport">
      <el-form label-width="100px">
        <el-form-item label="目标方向">
          <el-select v-model="importDirectionId" placeholder="导入到哪个岗位方向" style="width:100%">
            <el-option v-for="d in directionList" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="JSON 文件">
          <input ref="fileInputRef" type="file" accept=".json,application/json" style="display:none" @change="onFileChange" />
          <el-button @click="pickFile">选择 JSON 文件</el-button>
          <span class="file-name">{{ importFileName || '未选择文件' }}</span>
        </el-form-item>
      </el-form>

      <div class="import-tip">
        <p>文件格式：JSON 数组，单次最多 200 条。示例：</p>
        <pre>[{ "content": "题干（必填）", "category": "基础", "difficulty": 2,
  "referenceAnswer": "参考答案", "scorePoints": "要点1,要点2" }]</pre>
        <p>content 必填；category 缺省为「综合」，difficulty 缺省为 2；失败行会跳过，不影响其他行。</p>
        <el-button link type="primary" @click="downloadTemplate">下载模板</el-button>
      </div>

      <div v-if="importResult" class="import-result">
        <el-alert
          :type="importResult.failed ? 'warning' : 'success'"
          :closable="false"
          show-icon
          :title="`导入完成：成功 ${importResult.imported} 条，失败 ${importResult.failed} 条`"
        />
        <el-table
          v-if="importResult.errors && importResult.errors.length"
          :data="importResult.errors"
          size="small"
          border
          style="margin-top:10px"
        >
          <el-table-column prop="row" label="行号" width="80" />
          <el-table-column prop="reason" label="失败原因" />
        </el-table>
      </div>

      <template #footer>
        <el-button @click="importVisible = false">关闭</el-button>
        <el-button type="primary" :loading="importing" @click="submitImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const directionList = ref([])
const tableData = ref([])
const pageTotal = ref(0)
const dialogVisible = ref(false)
const loading = ref(false)
const saving = ref(false)

// 新增岗位方向
const directionDialogVisible = ref(false)
const directionSaving = ref(false)
const directionForm = ref({ name: '', description: '', roundCount: 2 })

// 批量导入
const importVisible = ref(false)
const importDirectionId = ref(null)
const importFileName = ref('')
const importFile = ref(null)
const importing = ref(false)
const importResult = ref(null)
const fileInputRef = ref(null)

const filter = ref({
  directionId: null,
  difficulty: null,
  keyword: '',
  pageNum: 1,
  pageSize: 10
})

const emptyForm = () => ({
  id: null,
  directionId: null,
  category: '',
  difficulty: 2,
  content: '',
  referenceAnswer: '',
  scorePoints: ''
})
const editForm = ref(emptyForm())

const loadDirection = async () => {
  try {
    const res = await request.get('/directions')
    directionList.value = res.data || []
  } catch (e) { /* 拦截器已提示 */ }
}

// api.md #5 GET /questions/page
const loadList = async () => {
  loading.value = true
  try {
    const params = {}
    if (filter.value.directionId !== null) params.directionId = filter.value.directionId
    if (filter.value.difficulty !== null) params.difficulty = filter.value.difficulty
    if (filter.value.keyword) params.keyword = filter.value.keyword
    params.pageNum = filter.value.pageNum
    params.pageSize = filter.value.pageSize

    const res = await request.get('/questions/page', { params })
    tableData.value = res.data?.records || []
    pageTotal.value = res.data?.total || 0
  } catch (e) {
    tableData.value = []
    pageTotal.value = 0
  } finally {
    loading.value = false
  }
}

const openEditModal = async (row = null) => {
  dialogVisible.value = true
  if (row) {
    // 列表接口按 api.md #5 不返回参考答案与评分要点，编辑前先取详情，
    // 否则保存时会把原有参考答案覆盖成空
    let detail = row
    try {
      const res = await request.get(`/questions/${row.id}`)
      detail = res.data || row
    } catch (e) { /* 取详情失败则退化为用列表行数据 */ }
    editForm.value = {
      id: detail.id,
      directionId: detail.directionId,
      category: detail.category,
      difficulty: detail.difficulty,
      content: detail.content,
      referenceAnswer: detail.referenceAnswer || '',
      scorePoints: detail.scorePoints || ''
    }
  } else {
    editForm.value = emptyForm()
  }
}

// api.md #7 新增 POST /questions；#8 修改 PUT /questions/{id}
const submitEdit = async () => {
  saving.value = true
  try {
    if (editForm.value.id) {
      await request.put(`/questions/${editForm.value.id}`, editForm.value)
    } else {
      await request.post('/questions', editForm.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadList()
  } catch (e) { /* 拦截器已提示 */ } finally {
    saving.value = false
  }
}

// api.md #9 DELETE /questions/{id}
const handleDel = async (id) => {
  try {
    await ElMessageBox.confirm('确定删除这道题吗？', '提示', { type: 'warning' })
    await request.delete(`/questions/${id}`)
    ElMessage.success('删除成功')
    loadList()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') { /* 拦截器已提示 */ }
  }
}

// api.md #4 POST /directions（教师）
const openDirectionModal = () => {
  directionForm.value = { name: '', description: '', roundCount: 2 }
  directionDialogVisible.value = true
}

const submitDirection = async () => {
  const name = (directionForm.value.name || '').trim()
  if (!name) {
    ElMessage.warning('请输入方向名称')
    return
  }
  directionSaving.value = true
  try {
    await request.post('/directions', {
      name,
      description: directionForm.value.description || null,
      roundCount: directionForm.value.roundCount
    })
    ElMessage.success('方向新增成功')
    directionDialogVisible.value = false
    await loadDirection()
  } catch (e) {
    // 409「该方向已存在」由 request.js 拦截器提示；保留弹窗让用户改名字
  } finally {
    directionSaving.value = false
  }
}

// api.md #10 POST /questions/import（multipart：file + directionId）
const openImportModal = () => {
  importVisible.value = true
  importDirectionId.value = filter.value.directionId || null
  importResult.value = null
}

const resetImport = () => {
  importDirectionId.value = null
  importFileName.value = ''
  importFile.value = null
  importResult.value = null
  importing.value = false
  if (fileInputRef.value) fileInputRef.value.value = ''
}

const pickFile = () => {
  if (fileInputRef.value) fileInputRef.value.click()
}

const onFileChange = (e) => {
  const file = e.target.files && e.target.files[0]
  importResult.value = null
  if (!file) {
    importFile.value = null
    importFileName.value = ''
    return
  }
  if (!/\.json$/i.test(file.name)) {
    ElMessage.warning('请选择 .json 文件')
    e.target.value = ''
    importFile.value = null
    importFileName.value = ''
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('文件不能超过 5MB')
    e.target.value = ''
    importFile.value = null
    importFileName.value = ''
    return
  }
  importFile.value = file
  importFileName.value = file.name
}

const submitImport = async () => {
  if (!importDirectionId.value) {
    ElMessage.warning('请选择目标岗位方向')
    return
  }
  if (!importFile.value) {
    ElMessage.warning('请选择 JSON 文件')
    return
  }
  importing.value = true
  try {
    const fd = new FormData()
    fd.append('file', importFile.value)
    fd.append('directionId', String(importDirectionId.value))
    const res = await request.post('/questions/import', fd)
    importResult.value = res.data
    if (res.data?.imported > 0) {
      ElMessage.success(`成功导入 ${res.data.imported} 条`)
      loadList()
      loadDirection()
    }
  } catch (e) { /* 拦截器已提示 */ } finally {
    importing.value = false
  }
}

const downloadTemplate = () => {
  const template = [
    {
      content: '示例：请介绍一下 HashMap 的底层结构',
      category: '基础',
      difficulty: 2,
      referenceAnswer: '数组 + 链表 + 红黑树，扩容与哈希冲突处理……',
      scorePoints: '数组,链表,红黑树,扩容'
    }
  ]
  const blob = new Blob([JSON.stringify(template, null, 2)], { type: 'application/json;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '题库导入模板.json'
  a.click()
  URL.revokeObjectURL(url)
}

onMounted(() => {
  loadDirection()
  loadList()
})
</script>

<style scoped>
.page { padding: 20px; }
.filter-bar { display: flex; align-items: center; flex-wrap: wrap; }
.file-name { margin-left: 10px; color: #666; font-size: 13px; }
.import-tip { background: #fafafa; border: 1px solid #eee; border-radius: 4px; padding: 10px 12px; font-size: 13px; color: #666; }
.import-tip p { margin: 4px 0; }
.import-tip pre { margin: 6px 0; white-space: pre-wrap; word-break: break-all; color: #333; }
.import-result { margin-top: 12px; }
</style>