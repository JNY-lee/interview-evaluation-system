<template>
  <div class="page">
    <div class="toolbar">
      <h2>用户管理</h2>
      <el-button type="primary" @click="openEdit()">新增用户</el-button>
    </div>

    <el-table :data="tableData" border v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="role" label="角色" width="110">
        <template #default="{ row }">
          <el-tag :type="row.role === 1 ? 'warning' : 'info'">
            {{ row.role === 1 ? '管理员' : '普通用户' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="pageNum"
      v-model:page-size="pageSize"
      :total="total"
      :page-sizes="[5, 10, 20]"
      layout="total, sizes, prev, pager, next, jumper"
      @change="loadList"
      style="margin-top: 16px; justify-content: flex-end"
    />

    <el-dialog
      v-model="dialogVisible"
      :title="editForm.id ? '编辑用户' : '新增用户'"
      width="500px"
    >
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="editForm.username" :disabled="!!editForm.id" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="editForm.password"
            type="password"
            show-password
            :placeholder="editForm.id ? '留空则不修改' : '必填'"
          />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="editForm.role" style="width: 100%">
            <el-option label="管理员 (1)" :value="1" />
            <el-option label="普通用户 (2)" :value="2" />
          </el-select>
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

const tableData = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)

const emptyForm = () => ({
  id: null,
  username: '',
  password: '',
  email: '',
  role: 2
})
const editForm = ref(emptyForm())

const loadList = async () => {
  loading.value = true
  try {
    // 后端返回 MyBatis-Plus Page：{ records, total, current, size, pages }
    const page = await request.get('/users/page', {
      params: { pageNum: pageNum.value, pageSize: pageSize.value }
    })
    tableData.value = page.records || []
    total.value = page.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

const openEdit = (row = null) => {
  if (row) {
    editForm.value = {
      id: row.id,
      username: row.username,
      password: '',
      email: row.email || '',
      role: row.role
    }
  } else {
    editForm.value = emptyForm()
  }
  dialogVisible.value = true
}

const submitEdit = async () => {
  if (!editForm.value.username) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!editForm.value.id && !editForm.value.password) {
    ElMessage.warning('请输入密码')
    return
  }
  saving.value = true
  try {
    if (editForm.value.id) {
      // PUT /api/users —— body 里必须带 id
      const body = {
        id: editForm.value.id,
        username: editForm.value.username,
        email: editForm.value.email,
        role: editForm.value.role
      }
      // 密码留空则不传，updateById 会忽略 null，原密码不变
      if (editForm.value.password) body.password = editForm.value.password
      await request.put('/users', body)
      ElMessage.success('更新成功')
    } else {
      // POST /api/users/register —— 返回 201 + 纯文本提示
      await request.post('/users/register', {
        username: editForm.value.username,
        password: editForm.value.password,
        email: editForm.value.email,
        role: editForm.value.role
      })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadList()
  } catch (e) {
    // 409 用户名重复时，拦截器会显示 "User already exists"
  } finally {
    saving.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '提示', {
      type: 'warning'
    })
    await request.delete(`/users/${row.id}`)
    ElMessage.success('删除成功')
    loadList()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') {
      // 拦截器已提示
    }
  }
}

onMounted(loadList)
</script>

<style scoped>
.page { padding: 20px; }
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.toolbar h2 { margin: 0; }
</style>