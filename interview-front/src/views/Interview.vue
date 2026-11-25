<template>
<div class="interview-page">
  <h2>模拟面试</h2>
  <el-select v-model="selectedDirection" placeholder="选择岗位方向">
    <el-option v-for="d in dirList" :key="d.id" :label="d.name" :value="d.id" />
  </el-select>
  <el-button type="primary" style="margin-left:10px;background:#e67722;border-color:#e67722" @click="startInterview" :disabled="!selectedDirection">开始面试</el-button>

  <div v-if="curQuestion" class="q-block">
    <h3>题目{{ curQuestion.sequenceNo }}：{{ curQuestion.content }}</h3>

    <div v-if="followUp" class="follow-block">
      <el-alert :title="'追问：' + (followUp.content || '')" type="warning" :closable="false" />
    </div>

    <el-input v-model="answerText" type="textarea" rows="6" placeholder="在此输入你的回答" />
    <el-button style="margin-top:10px" type="primary" :loading="submitting" @click="submitAnswer">提交答案</el-button>
    <el-button style="margin-top:10px;margin-left:10px" @click="finishInterview">结束面试</el-button>
  </div>
</div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'

const router = useRouter()

const dirList = ref([])
const selectedDirection = ref(null)
const sessionId = ref(null)
const curQuestion = ref(null)
const answerText = ref('')
const followUp = ref(null)
const submitting = ref(false)

let questionStartTime = 0   // 当前题开始作答时间戳

const loadDir = async () => {
  try {
    const res = await request.get('/directions')
    dirList.value = res.data || []
  } catch (e) { /* 拦截器已提示 */ }
}

// api.md #11 POST /interviews/start
const startInterview = async () => {
  try {
    const res = await request.post('/interviews/start', {
      directionId: selectedDirection.value,
      roundNo: 1
    })
    sessionId.value = res.data.sessionId
    curQuestion.value = res.data.firstQuestion
    answerText.value = ''
    followUp.value = null
    questionStartTime = Date.now()
  } catch (e) { /* 拦截器已提示 */ }
}

// api.md #13 answer + #12 next
const submitAnswer = async () => {
  if (!answerText.value.trim() || submitting.value) return
  submitting.value = true
  try {
    const answerSeconds = Math.max(1, Math.round((Date.now() - questionStartTime) / 1000))

    const resAnswer = await request.post(`/interviews/${sessionId.value}/answer`, {
      questionId: curQuestion.value.id,
      sequenceNo: curQuestion.value.sequenceNo,
      answerText: answerText.value,
      answerSeconds
    })
    followUp.value = resAnswer.data?.followUp || null

    const resNext = await request.get(`/interviews/${sessionId.value}/next`, {
      params: { currentSeq: curQuestion.value.sequenceNo }
    })

    if (resNext.data?.isLast) {
      await finishInterview()
    } else {
      curQuestion.value = resNext.data.question
      answerText.value = ''
      questionStartTime = Date.now()
    }
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}

// api.md #14 POST /interviews/{sid}/finish
const finishInterview = async () => {
  try {
    const res = await request.post(`/interviews/${sessionId.value}/finish`, { abort: false })
    router.push({ name: 'Report', params: { sessionId: res.data.sessionId } })
  } catch (e) { /* 拦截器已提示 */ }
}

onMounted(loadDir)
</script>

<style scoped>
.interview-page { padding: 20px; }
.q-block { margin-top: 20px; padding: 20px; background: #fff; border-radius: 8px; }
.follow-block { margin: 12px 0; }
</style>