<template>
  <div class="page-container">
    <div class="page-title">题库管理</div>

    <div class="filter-bar">
      <el-select v-model="filter.directionId" placeholder="选择岗位方向" clearable style="width: 200px">
        <el-option v-for="d in directionList" :key="d.id" :label="d.name" :value="d.id" />
      </el-select>
      <el-select v-model="filter.difficulty" placeholder="难度" clearable style="width: 140px">
        <el-option label="易" :value="1" />
        <el-option label="中" :value="2" />
        <el-option label="难" :value="3" />
      </el-select>
      <el-input v-model="filter.keyword" placeholder="搜索题干关键词" clearable style="width: 240px" />
      <el-button type="primary" :icon="Search" @click="loadList">查询</el-button>
      <el-button type="success" :icon="Plus" @click="openDialog()">新增题目</el-button>
    </div>

    <el-table :data="tableData" border stripe style="margin-top: 20px">
      <el-table-column prop="id" label="编号" width="70" />
      <el-table-column prop="directionName" label="岗位方向" width="130" />
      <el-table-column prop="category" label="分类" width="90" />
      <el-table-column label="难度" width="80">
        <template #default="{ row }">
          <el-tag :type="row.difficulty === 1 ? 'success' : row.difficulty === 2 ? 'warning' : 'danger'">
            {{ ['', '易', '中', '难'][row.difficulty] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="题干" min-width="260" show-overflow-tooltip />
      <el-table-column prop="referenceAnswer" label="参考答案" min-width="260" show-overflow-tooltip />
      <el-table-column prop="scorePoints" label="评分要点" width="180" show-overflow-tooltip />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" @click="openDialog(row)">编辑</el-button>
          <el-popconfirm title="确认删除该题目？" @confirm="handleDelete(row)">
            <template #reference>
              <el-button text type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editing.id ? '编辑题目' : '新增题目'" width="720px">
      <el-form :model="editing" label-width="100px">
        <el-form-item label="岗位方向">
          <el-select v-model="editing.directionId" style="width: 100%">
            <el-option v-for="d in directionList" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题目分类">
          <el-input v-model="editing.category" placeholder="如 基础/进阶/场景" />
        </el-form-item>
        <el-form-item label="难度">
          <el-radio-group v-model="editing.difficulty">
            <el-radio :value="1">易</el-radio>
            <el-radio :value="2">中</el-radio>
            <el-radio :value="3">难</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="题干">
          <el-input v-model="editing.content" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="参考答案">
          <el-input v-model="editing.referenceAnswer" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="评分要点">
          <el-input v-model="editing.scorePoints" placeholder="关键词逗号分隔" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { Search, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const filter = reactive({ directionId: null, difficulty: null, keyword: '' })
const tableData = ref([])
const directionList = ref([])
const dialogVisible = ref(false)
const editing = ref({})

const loadDirection = async () => {
  const res = await request.get('/direction/list')
  directionList.value = res || []
}

const loadList = async () => {
  const res = await request.get('/question/list', { params: filter })
  tableData.value = res || []
}

const openDialog = (row) => {
  editing.value = row ? { ...row } : {
    directionId: null, category: '', difficulty: 2, content: '', referenceAnswer: '', scorePoints: ''
  }
  dialogVisible.value = true
}

const handleSave = async () => {
  await request.post('/question/save', editing.value)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadList()
}

const handleDelete = async (row) => {
  await request.delete(`/question/${row.id}`)
  ElMessage.success('删除成功')
  loadList()
}

onMounted(() => {
  loadDirection()
  loadList()
})
</script>
