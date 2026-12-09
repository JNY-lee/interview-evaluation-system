<template>
<div class="page">
  <div class="page-head">
    <h2>学生管理</h2>
    <el-button type="primary" style="background:#e67722;border-color:#e67722" @click="openCreate">
      添加学生
    </el-button>
  </div>

  <el-card class="filter-card">
    <div class="filter-bar">
      <el-input
        v-model="filter.keyword"
        placeholder="登录名 / 姓名"
        clearable
        style="width:200px"
        @keyup.enter="loadList"
        @clear="loadList"
      />
      <el-select v-model="filter.status" placeholder="状态（全部）" clearable style="width:150px;margin-left:10px" @change="loadList">
        <el-option label="在读" :value="1" />
        <el-option label="已毕业/停用" :value="0" />
      </el-select>
      <el-button type="primary" style="margin-left:10px" @click="loadList">查询</el-button>
      <el-button style="margin-left:8px" @click="handleReset">重置</el-button>
      <span class="total-tip">共 {{ total }} 名学生</span>
    </div>
  </el-card>

  <el-table :data="tableData" border v-loading="loading" style="margin-top:15px">
    <el-table-column prop="id" label="ID" width="70" />
    <el-table-column prop="username" label="登录名" width="130" />
    <el-table-column prop="realName" label="姓名" width="110" />
    <el-table-column prop="className" label="班级" />
    <el-table-column label="状态" width="120">
      <template #default="scope">
        <el-tag :type="scope.row.status === 0 ? 'info' : 'success'" effect="plain">
          {{ scope.row.status === 0 ? '已毕业/停用' : '在读' }}
        </el-tag>
      </template>
    </el-table-column>
    <el-table-column label="创建时间" width="170">
      <template #default="scope">{{ formatDate(scope.row.createdAt) }}</template>
    </el-table-column>
    <el-table-column label="操作" width="140">
      <template #default="scope">
        <el-button
          v-if="scope.row.status === 1"
          size="small"
          type="warning"
          @click="changeStatus(scope.row, 0)"
        >设为毕业</el-button>
        <el-button
          v-else
          size="small"
          type="success"
          @click="changeStatus(scope.row, 1)"
        >恢复在读</el-button>
      </template>
    </el-table-column>
  </el-table>

  <el-pagination
    :total="total"
    v-model:current-page="filter.pageNum"
    v-model:page-size="filter.pageSize"
    layout="total, sizes, prev, pager, next, jumper"
    @change="loadList"
    style="margin-top:12px"
  />

  <el-dialog v-model="dialogVisible" title="添加学生" width="480px">
    <el-form :model="createForm" label-width="90px">
      <el-form-item label="登录名" required>
        <el-input v-model="createForm.username" maxlength="50" placeholder="字母、数字、下划线，3~50 位" />
      </el-form-item>
      <el-form-item label="初始密码" required>
        <el-input v-model="createForm.password" maxlength="100" show-password placeholder="至少 6 位" />
      </el-form-item>
      <el-form-item label="姓名" required>
        <el-input v-model="createForm.realName" maxlength="50" />
      </el-form-item>
      <el-form-item label="班级">
        <el-input v-model="createForm.className" maxlength="50" placeholder="例如：26演示软件2班" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submitCreate">保存</el-button>
    </template>
  </el-dialog>
</div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const tableData = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const filter = ref({ keyword: '', status: null, pageNum: 1, pageSize: 10 })
const createForm = ref({ username: '', password: '123456', realName: '', className: '' })

const loadList = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: filter.value.pageNum,
      pageSize: filter.value.pageSize
    }
    if (filter.value.keyword) params.keyword = filter.value.keyword.trim()
    if (filter.value.status !== null) params.status = filter.value.status
    const res = await request.get('/users/page', { params })
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  createForm.value = { username: '', password: '123456', realName: '', className: '' }
  dialogVisible.value = true
}

const submitCreate = async () => {
  if (!createForm.value.username.trim() || !createForm.value.password || !createForm.value.realName.trim()) {
    ElMessage.warning('登录名、密码、姓名不能为空')
    return
  }
  saving.value = true
  try {
    await request.post('/users', createForm.value)
    ElMessage.success('学生添加成功')
    dialogVisible.value = false
    filter.value.pageNum = 1
    loadList()
  } catch (e) { /* 拦截器已提示 */ } finally {
    saving.value = false
  }
}

const changeStatus = async (row, status) => {
  const action = status === 0 ? '设为毕业' : '恢复在读'
  try {
    await ElMessageBox.confirm(`确定将「${row.realName}」${action}吗？`, '提示', { type: 'warning' })
    await request.put(`/users/${row.id}/status`, null, { params: { status } })
    ElMessage.success(`${action}成功`)
    loadList()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') { /* 拦截器已提示 */ }
  }
}

const handleReset = () => {
  filter.value = { keyword: '', status: null, pageNum: 1, pageSize: 10 }
  loadList()
}

const formatDate = (value) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 19)
}

onMounted(loadList)
</script>

<style scoped>
.page { padding: 20px; }
.page-head { display: flex; align-items: center; justify-content: space-between; }
.filter-card { margin-top: 12px; }
.filter-bar { display: flex; align-items: center; flex-wrap: wrap; }
.total-tip { margin-left: auto; color: #64748b; font-size: 13px; }
h2 { margin: 0; }
</style>
