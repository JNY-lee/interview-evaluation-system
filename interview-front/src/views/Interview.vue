<template>
<div class="interview-page">
  <h2>模拟面试</h2>
  <div class="start-bar">
    <el-select v-model="selectedDirection" placeholder="选择岗位方向" :disabled="!!sessionId" @change="handleDirectionChange">
      <el-option v-for="d in dirList" :key="d.id" :label="d.name" :value="d.id" />
    </el-select>
    <el-select v-model="selectedRound" placeholder="选择轮次" style="width:130px;margin-left:10px" :disabled="!!sessionId">
      <el-option v-for="n in roundCount" :key="n" :label="`第 ${n} 轮`" :value="n" />
    </el-select>
    <el-button
      type="primary"
      style="margin-left:10px"
      @click="startInterview"
      :disabled="!selectedDirection || !!sessionId"
    >开始面试</el-button>
  </div>

  <div v-if="curQuestion" class="q-block">
    <div class="round-hint">
      当前为第 {{ selectedRound }} 轮面试
      <span class="type-hint">题型：{{ currentTypeLabel }}　难度：{{ difficultyLabel }}</span>
    </div>
    <div class="progress-line">
      <el-progress :percentage="progressPercent" :stroke-width="10" style="flex:1" />
      <span class="remain">剩余 {{ remainCount }} 题</span>
    </div>

    <h3>题目{{ curQuestion.sequenceNo }}：{{ curQuestion.content }}</h3>

    <div v-if="followUp" class="follow-block">
      <el-alert :title="'追问：' + (followUp.content || '')" type="warning" :closable="false" />
    </div>

    <template v-if="isShort">
      <el-input
        v-model="shortText"
        type="textarea"
        rows="6"
        placeholder="在此输入你的回答"
        :disabled="!!followUp"
      />
      <div class="word-count">{{ shortText.length }} 字</div>
    </template>

    <template v-else>
      <div class="choice-box">
        <el-radio-group
          v-if="isSingle || isJudge"
          v-model="selectedSingle"
          class="choice-group"
          :disabled="!!followUp"
        >
          <el-radio
            v-for="(opt, index) in curQuestion.options"
            :key="index"
            :label="letter(index)"
            class="choice-item"
          >{{ opt }}</el-radio>
        </el-radio-group>

        <el-checkbox-group
          v-else-if="isMultiple"
          v-model="selectedMulti"
          class="choice-group"
          :disabled="!!followUp"
        >
          <el-checkbox
            v-for="(opt, index) in curQuestion.options"
            :key="index"
            :label="letter(index)"
            class="choice-item"
          >{{ opt }}</el-checkbox>
        </el-checkbox-group>
      </div>
      <div class="choice-tip">{{ isMultiple ? '多选题：选完所有正确选项后提交' : '选择你认为正确的选项' }}</div>
    </template>

    <el-button v-if="!followUp" style="margin-top:10px" type="primary" :loading="submitting" :disabled="generating" @click="submitAnswer">
      提交答案
    </el-button>
    <el-button v-else style="margin-top:10px" type="primary" :loading="submitting" :disabled="generating" @click="continueNext">
      继续下一题
    </el-button>
    <el-button style="margin-top:10px;margin-left:10px" :disabled="generating" @click="handleFinishClick">
      结束面试
    </el-button>
    <span v-if="generating" class="generating">正在生成评测报告…</span>
  </div>
</div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()

const dirList = ref([])
const selectedDirection = ref(null)
const selectedRound = ref(1)
const sessionId = ref(null)
const totalQuestions = ref(0)
const answeredCount = ref(0)
const curQuestion = ref(null)
const shortText = ref('')
const selectedSingle = ref('')
const selectedMulti = ref([])
const followUp = ref(null)
const submitting = ref(false)
const generating = ref(false)

let questionStartTime = 0

const roundCount = computed(() => {
  const current = dirList.value.find(item => item.id === selectedDirection.value)
  return current && current.roundCount ? current.roundCount : 2
})

const isShort = computed(() => curQuestion.value?.questionType === 'SHORT_ANSWER')
const isMultiple = computed(() => curQuestion.value?.questionType === 'MULTIPLE_CHOICE')
const isJudge = computed(() => curQuestion.value?.questionType === 'TRUE_FALSE')
const isSingle = computed(() => curQuestion.value?.questionType === 'SINGLE_CHOICE')

const currentTypeLabel = computed(() => {
  if (isShort.value) return '简答题'
  if (isMultiple.value) return '多选题'
  if (isJudge.value) return '判断题'
  return '单选题'
})

const difficultyLabel = computed(() => {
  const value = curQuestion.value?.difficulty
  if (value === 1) return '简单'
  if (value === 3) return '困难'
  return '中等'
})

const answerText = computed(() => {
  if (isShort.value) return shortText.value
  if (isMultiple.value) return selectedMulti.value.slice().sort().join(',')
  return selectedSingle.value
})

const progressPercent = computed(() => {
  if (!totalQuestions.value) return 0
  const seq = curQuestion.value?.sequenceNo || 0
  return Math.min(100, Math.round((seq / totalQuestions.value) * 100))
})
const remainCount = computed(() =>
  Math.max(0, totalQuestions.value - (curQuestion.value?.sequenceNo || 0))
)

const letter = (index) => String.fromCharCode(65 + index)

const loadDir = async () => {
  try {
    const res = await request.get('/directions')
    dirList.value = res.data || []
  } catch (e) { /* 拦截器已提示 */ }
}

const handleDirectionChange = () => {
  if (selectedRound.value > roundCount.value) {
    selectedRound.value = 1
  }
}

const resetAnswer = () => {
  shortText.value = ''
  selectedSingle.value = ''
  selectedMulti.value = []
  followUp.value = null
  questionStartTime = Date.now()
}

const startInterview = async () => {
  try {
    const res = await request.post('/interviews/start', {
      directionId: selectedDirection.value,
      roundNo: selectedRound.value
    })
    sessionId.value = res.data.sessionId
    totalQuestions.value = res.data.totalQuestions || 0
    answeredCount.value = 0
    curQuestion.value = res.data.firstQuestion
    resetAnswer()
  } catch (e) { /* 拦截器已提示 */ }
}

const submitAnswer = async () => {
  const text = answerText.value
  if (!text || !text.trim() || submitting.value) {
    ElMessage.warning('请先作答')
    return
  }
  submitting.value = true
  try {
    const answerSeconds = Math.max(1, Math.round((Date.now() - questionStartTime) / 1000))
    const resAnswer = await request.post(`/interviews/${sessionId.value}/answer`, {
      questionId: curQuestion.value.id,
      sequenceNo: curQuestion.value.sequenceNo,
      answerText: text,
      answerSeconds
    })
    answeredCount.value += 1
    followUp.value = resAnswer.data?.followUp || null
    if (followUp.value) return
    await goNext()
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}

const goNext = async () => {
  const resNext = await request.get(`/interviews/${sessionId.value}/next`, {
    params: { currentSeq: curQuestion.value.sequenceNo }
  })

  if (resNext.data?.isLast) {
    await finishInterview()
  } else {
    curQuestion.value = resNext.data.question
    resetAnswer()
  }
}

const continueNext = async () => {
  if (submitting.value) return
  submitting.value = true
  try {
    await goNext()
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}

const handleFinishClick = async () => {
  const tip = answeredCount.value < totalQuestions.value
    ? `当前已答 ${answeredCount.value}/${totalQuestions.value} 题，提前结束会让总分偏高或不准确，确定结束吗？`
    : '确定结束本次面试吗？结束后将生成评测报告。'
  try {
    await ElMessageBox.confirm(tip, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  await finishInterview()
}

const finishInterview = async () => {
  generating.value = true
  let tip = null
  try {
    tip = ElMessage({ message: '正在生成评测报告…', type: 'info', duration: 0 })
    const res = await request.post(`/interviews/${sessionId.value}/finish`, { abort: false })
    const sid = res.data?.sessionId || sessionId.value
    if (tip) tip.close()
    router.push({ name: 'Report', params: { sessionId: sid } })
  } catch (e) {
    if (tip) tip.close()
    /* 拦截器已提示 */
  } finally {
    generating.value = false
  }
}

onMounted(loadDir)
</script>

<style scoped>
.interview-page { padding: 20px; }
.start-bar { display: flex; align-items: center; flex-wrap: wrap; }
.q-block { margin-top: 20px; padding: 20px; background: #fff; border-radius: 8px; }
.round-hint { margin-bottom: 12px; color: #64748b; font-size: 14px; }
.type-hint { margin-left: 16px; color: #e67722; }
.progress-line { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; }
.remain { white-space: nowrap; color: #64748b; font-size: 14px; }
.follow-block { margin: 12px 0; }
.word-count { margin-top: 6px; text-align: right; color: #94a3b8; font-size: 12px; }
.choice-box { margin: 12px 0 4px; }
.choice-group { display: flex; flex-direction: column; gap: 10px; align-items: flex-start; }
.choice-item { margin-right: 0; }
.choice-tip { color: #94a3b8; font-size: 12px; }
.generating { margin-left: 12px; color: #f97316; font-size: 13px; }
h3 { font-size: 16px; color: #1e293b; }
</style>
