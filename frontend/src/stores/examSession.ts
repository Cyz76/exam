import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import type { Paper } from '../types/api'

export const useExamSessionStore = defineStore('examSession', () => {
  const paper = ref<Paper | null>(null)
  const answers = ref<Record<number, string | string[]>>({})
  const remainingSeconds = ref(0)

  const answeredCount = computed(() => {
    return Object.values(answers.value).filter(value => Array.isArray(value) ? value.length > 0 : Boolean(value)).length
  })

  function setPaper(value: Paper) {
    paper.value = value
    const initial: Record<number, string | string[]> = {}
    value.questions.forEach(question => {
      initial[question.questionId] = question.type === 'MULTIPLE' ? [] : ''
      if (!question.savedAnswerJson) return
      try {
        const parsed = JSON.parse(question.savedAnswerJson)
        initial[question.questionId] = Array.isArray(parsed) && question.type !== 'MULTIPLE' ? (parsed[0] || '') : parsed
      } catch {
        initial[question.questionId] = ''
      }
    })
    answers.value = initial
  }

  function reset() {
    paper.value = null
    answers.value = {}
    remainingSeconds.value = 0
  }

  return { paper, answers, remainingSeconds, answeredCount, setPaper, reset }
})
