<template>
  <div class="page">
    <h2>题库管理</h2>
    <div class="filter-bar">
      <el-select v-model="filter.directionId" placeholder="选择岗位方向" clearable @change="loadList">
        <el-option v-for="item in directionList" :key="item.id" :label="item.name" :value="item.id"></el-option>
      </el-select>
      <el-select v-model="filter.difficulty" placeholder="难度筛选" clearable @change="loadList">
        <el-option label="简单" :value="1"/>
        <el-option label="中等" :value="2"/>
        <el-option label="困难" :value="3"/>
      </el-select>
      <el-button type="primary" style="margin-left:10px;background:#e67722;border-color:#e67722" @click="openEditModal()">新增题目</el-button>
    </div>

    <el-table :data="tableData" border style="margin-top:15px">
      <el-table-column prop="id" label="ID" width="80"/>
      <el-table-column prop="category" label="分类"/>
      <el-table-column prop="difficulty" label="难度"/>
      <el-table-column prop="content" label="题干"/>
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
      @change="loadList"
      style="margin-top:12px"
    ></el-pagination>

    <!--编辑弹窗，简化占位-->
    <el-dialog v-model="dialogVisible" title="题目编辑">
      <el-form :model="editForm">
        <el-form-item label="岗位方向">
          <el-select v-model="editForm.directionId">
            <el-option v-for="d in directionList" :key="d.id" :label="d.name" :value="d.id"/>
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="editForm.category"></el-input>
        </el-form-item>
        <el-form-item label="难度">
          <el-input-number v-model="editForm.difficulty" :min="1" :max="3"></el-input-number>
        </el-form-item>
        <el-form-item label="题干">
          <el-input v-model="editForm.content" type="textarea"></el-input>
        </el-form-item>
        <el-form-item label="参考答案">
          <el-input v-model="editForm.referenceAnswer" type="textarea"></el-input>
        </el-form-item>
        <el-form-item label="评分要点(逗号分隔)">
          <el-input v-model="editForm.scorePoints"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import {ref,onMounted} from 'vue'
import request from '@/utils/request'

const directionList = ref([])
const tableData = ref([])
const pageTotal = ref(0)
const dialogVisible = ref(false)

const filter = ref({
  directionId:null,
  difficulty:null,
  keyword:'',
  pageNum:1,
  pageSize:10
})

const editForm = ref({
  id:null,
  directionId:null,
  category:'',
  difficulty:2,
  content:'',
  referenceAnswer:'',
  scorePoints:''
})

const loadDirection = async ()=>{
  const res = await request.get('/directions')
  directionList.value = res.data
}

// api.md：GET /questions/page
const loadList = async ()=>{
  const params = { ...filter.value }
  if(params.directionId === null) delete params.directionId
  if(params.difficulty === null) delete params.difficulty
  const res = await request.get('/questions/page',{ params })
  tableData.value = res.data.records
  pageTotal.value = res.data.total
}

const openEditModal = (row=null)=>{
  dialogVisible.value = true
  if(row){
    editForm.value = {...row}
  }else{
    editForm.value = {
      id:null,
      directionId:null,
      category:'',
      difficulty:2,
      content:'',
      referenceAnswer:'',
      scorePoints:''
    }
  }
}

//新增POST /questions；修改PUT /questions/{id}
const submitEdit = async ()=>{
  if(editForm.value.id){
    await request.put(`/questions/${editForm.value.id}`, editForm.value)
  }else{
    await request.post('/questions', editForm.value)
  }
  dialogVisible.value = false
  loadList()
}

//DELETE /questions/{id}
const handleDel = async (id)=>{
  await request.delete(`/questions/${id}`)
  loadList()
}

onMounted(()=>{
  loadDirection()
  loadList()
})
</script>
<style scoped>
.page {
  padding:20px;
}
.filter-bar{
  display:flex;
  align-items:center;
}
</style>
