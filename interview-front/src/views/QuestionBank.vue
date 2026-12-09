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
      <el-table-column label="题型" width="100">
        <template #default="scope">{{ typeLabel(scope.row.questionType) }}</template>
      </el-table-column>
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
        <el-form-item label="题型">
          <el-select v-model="editForm.questionType" style="width:100%" @change="handleTypeChange">
            <el-option label="单选题" value="SINGLE_CHOICE" />
            <el-option label="多选题" value="MULTIPLE_CHOICE" />
            <el-option label="判断题" value="TRUE_FALSE" />
            <el-option label="简答题" value="SHORT_ANSWER" />
          </el-select>
        </el-form-item>
        <template v-if="isObjectiveType(editForm.questionType)">
          <el-form-item label="选项">
            <el-input
              v-model="editForm.options"
              type="textarea"
              :rows="4"
              placeholder="每行一个选项，例如：&#10;A. 数组&#10;B. 链表"
            />
          </el-form-item>
          <el-form-item label="正确答案">
            <el-input v-model="editForm.correctAnswer" placeholder="单选填 A；多选填 A,C；判断填 A 或 B" />
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="参考答案">
            <el-input v-model="editForm.referenceAnswer" type="textarea" />
          </el-form-item>
          <el-form-item label="评分要点">
            <el-input v-model="editForm.scorePoints" placeholder="关键词,关键词" />
          </el-form-item>
        </template>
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
  "questionType": "SINGLE_CHOICE", "options": ["A. 数组", "B. 链表"],
  "correctAnswer": "B" }]</pre>
        <p>content 必填；questionType 可填 SINGLE_CHOICE / MULTIPLE_CHOICE / TRUE_FALSE / SHORT_ANSWER；
          简答题用 referenceAnswer + scorePoints，客观题用 options + correctAnswer。</p>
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
  questionType: 'SHORT_ANSWER',
  options: '',
  correctAnswer: '',
  content: '',
  referenceAnswer: '',
  scorePoints: ''
})
const editForm = ref(emptyForm())

const typeLabel = (type) => {
  if (type === 'SINGLE_CHOICE') return '单选题'
  if (type === 'MULTIPLE_CHOICE') return '多选题'
  if (type === 'TRUE_FALSE') return '判断题'
  return '简答题'
}

const isObjectiveType = (type) =>
  type === 'SINGLE_CHOICE' || type === 'MULTIPLE_CHOICE' || type === 'TRUE_FALSE'

const optionsToText = (raw) => {
  if (!raw) return ''
  try {
    const parsed = JSON.parse(raw)
    if (Array.isArray(parsed)) return parsed.join('\n')
  } catch (e) { /* 兼容旧数据：每行一个选项 */ }
  return raw
}

const optionsToJson = (text) => {
  const lines = (text || '')
    .split('\n')
    .map(item => item.trim())
    .filter(Boolean)
  return JSON.stringify(lines)
}

const handleTypeChange = (type) => {
  if (type === 'TRUE_FALSE') {
    if (!editForm.value.options) editForm.value.options = 'A. 对\nB. 错'
    if (!['A', 'B'].includes(editForm.value.correctAnswer)) editForm.value.correctAnswer = 'A'
  }
  if (type === 'SHORT_ANSWER') {
    editForm.value.options = ''
    editForm.value.correctAnswer = ''
  }
}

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
      questionType: detail.questionType || 'SHORT_ANSWER',
      options: optionsToText(detail.options),
      correctAnswer: detail.correctAnswer || '',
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
    const objective = isObjectiveType(editForm.value.questionType)
    const payload = {
      ...editForm.value,
      options: objective ? optionsToJson(editForm.value.options) : '',
      correctAnswer: objective ? (editForm.value.correctAnswer || '').trim().toUpperCase() : ''
    }
    if (editForm.value.id) {
      await request.put(`/questions/${editForm.value.id}`, payload)
    } else {
      await request.post('/questions', payload)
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
      questionType: 'SHORT_ANSWER',
      referenceAnswer: '数组 + 链表 + 红黑树，扩容与哈希冲突处理……',
      scorePoints: '数组,链表,红黑树,扩容'
    },
    {
      content: '示例：以下哪个是 Java 基本数据类型？',
      category: '基础',
      difficulty: 1,
      questionType: 'SINGLE_CHOICE',
      options: ['A. String', 'B. int', 'C. ArrayList', 'D. Integer'],
      correctAnswer: 'B'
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