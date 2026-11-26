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

onMounted(() => {
  loadDirection()
  loadList()
})
</script>

<style scoped>
.page { padding: 20px; }
.filter-bar { display: flex; align-items: center; flex-wrap: wrap; }
</style>