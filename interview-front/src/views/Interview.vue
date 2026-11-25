<template>
<div class="interview-page">
  <h2>模拟面试</h2>
  <el-select v-model="selectedDirection" placeholder="选择岗位方向">
    <el-option v-for="d in dirList" :key="d.id" :label="d.name" :value="d.id"/>
  </el-select>
  <el-button type="primary" style="margin-left:10px;background:#e67722;border-color:#e67722" @click="startInterview" :disabled="!selectedDirection">开始面试</el-button>

  <div v-if="curQuestion" class="q-block">
    <h3>题目{{ curQuestion.sequenceNo }}：{{curQuestion.content}}</h3>

    <div v-if="followUp" class="follow-block">
      <el-alert title="追问：{{ followUp.content }}" type="warning" :closable="false"></el-alert>
    </div>

    <el-input v-model="answerText" type="textarea" rows="6" placeholder="在此输入你的回答"></el-input>
    <el-button style="margin-top:10px" type="primary" @click="submitAnswer">提交答案</el-button>
    <el-button style="margin-top:10px;margin-left:10px" @click="finishInterview">结束面试</el-button>
  </div>
</div>
</template>

<script setup>
import {ref,onMounted} from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
const router = useRouter()

const dirList = ref([])
const selectedDirection = ref(null)
const sessionId = ref(null)
const curQuestion = ref(null)
const answerText = ref('')
const followUp = ref(null)

// P0修复：answerMap改为ref，不再用reactive
const answerMap = ref({})

const loadDir = async ()=>{
  const res = await request.get('/directions')
  dirList.value = res.data
}

// 1. POST /interviews/start 开启会话
const startInterview = async ()=>{
  const res = await request.post('/interviews/start',{directionId:selectedDirection.value,roundNo:1})
  sessionId.value = res.data.sessionId
  curQuestion.value = res.data.firstQuestion
  answerMap.value = {}
  answerText.value = ''
  followUp.value = null
}

// 2.提交作答 POST /interviews/{sessionId}/answer
const submitAnswer = async ()=>{
  if(!answerText.value.trim()) return
  // 保存当前题答案
  answerMap.value[curQuestion.value.id] = answerText.value

  const resAnswer = await request.post(`/interviews/${sessionId.value}/answer`,{
    questionId: curQuestion.value.id,
    sequenceNo: curQuestion.value.sequenceNo,
    answerText: answerText.value,
    answerSeconds: 120
  })
  //拿到追问
  followUp.value = resAnswer.data.followUp || null

  //请求下一题 GET /interviews/{sessionId}/next?currentSeq=xxx
  const resNext = await request.get(`/interviews/${sessionId.value}/next`,{
    params:{ currentSeq: curQuestion.value.sequenceNo }
  })

  if(resNext.data.isLast){
    //最后一题直接结束
    await finishInterview()
  }else{
    curQuestion.value = resNext.data.question
    //回填历史答案
    answerText.value = answerMap.value[curQuestion.value.id] || ''
  }
}

//3.结束面试 POST /interviews/{sessionId}/finish，跳转报告
const finishInterview = async ()=>{
  const res = await request.post(`/interviews/${sessionId.value}/finish`,{abort:false})
  router.push({name:'report',params:{sessionId:res.data.sessionId}})
}

onMounted(()=>loadDir())
</script>
<style scoped>
.interview-page {
  padding:20px;
}
.q-block {
  margin-top:20px;
  padding:20px;
  background:#fff;
  border-radius:8px;
}
.follow-block{
  margin:12px 0;
}
</style>
