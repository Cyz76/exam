export interface PageResult<T> {
  total: number
  page: number
  size: number
  records: T[]
}

export interface User {
  id: number
  username: string
  nickname: string
  email?: string
  phone?: string
  avatarUrl?: string
  status: number
  roles: string[]
  createdAt?: string
}

export interface LoginResponse {
  token: string
  expiresAt: string
  user: User
}

export interface QuestionOption {
  id?: number
  questionId?: number
  label: string
  content: string
  sortOrder: number
  correct?: boolean
}

export interface Question {
  id: number
  stem: string
  type: QuestionType
  subject: string
  chapter?: string
  difficulty: string
  score: number
  analysis?: string
  answerJson?: string
  tagsJson?: string
  bankType?: QuestionBankType
  creatorId?: number
  editable?: boolean
  options: QuestionOption[]
  createdAt?: string
}

export type QuestionType = 'SINGLE' | 'MULTIPLE' | 'JUDGE' | 'FILL_BLANK' | 'SHORT_ANSWER'
export type QuestionBankType = 'PUBLIC' | 'PRIVATE'

export interface QuestionChapterCategory {
  chapter: string
  count: number
}

export interface QuestionSubjectCategory {
  subject: string
  count: number
  chapters: QuestionChapterCategory[]
}

export interface Exam {
  id: number
  name: string
  description?: string
  durationMinutes: number
  startTime: string
  endTime: string
  totalScore: number
  passScore: number
  status: 'DRAFT' | 'PUBLISHED' | 'ENDED'
  paperMode: string
  creatorId: number
  questionCount: number
  createdAt?: string
}

export interface ExamQuestion {
  questionId: number
  stem: string
  type: QuestionType
  subject: string
  chapter?: string
  difficulty: string
  defaultScore: number
  score: number
  sortOrder: number
}

export interface ExamRecord {
  id: number
  examId: number
  userId: number
  startTime: string
  submitTime?: string
  status: 'IN_PROGRESS' | 'SUBMITTED' | 'GRADED'
  durationSeconds?: number
}

export interface PaperOption {
  label: string
  content: string
}

export interface PaperQuestion {
  questionId: number
  stem: string
  type: QuestionType
  score: number
  sortOrder: number
  options: PaperOption[]
  savedAnswerJson?: string
}

export interface Paper {
  examId: number
  recordId: number
  examName: string
  durationMinutes: number
  startTime: string
  endTime: string
  recordStartTime: string
  recordStatus: string
  questions: PaperQuestion[]
}

export interface Score {
  id: number
  examId: number
  examName: string
  recordId: number
  userId: number
  username?: string
  objectiveScore: number
  subjectiveScore: number
  totalScore: number
  passed: boolean
  rankNo?: number
  status: string
  updatedAt?: string
}

export interface ScoreAnswer {
  questionId: number
  sortOrder?: number
  stem: string
  type: QuestionType
  subject?: string
  chapter?: string
  difficulty?: string
  maxScore: number
  score: number
  answerJson?: string
  correctAnswerJson?: string
  analysis?: string
  gradeStatus?: string
  comment?: string
  options: QuestionOption[]
}

export interface ScoreDetail extends Score {
  answers: ScoreAnswer[]
}

export interface GradingTask {
  answerId: number
  recordId: number
  examId: number
  examName: string
  userId: number
  username: string
  questionId: number
  stem: string
  maxScore: number
  answerJson: string
  correctAnswerJson?: string
  analysis?: string
  score: number
  comment?: string
}

export interface DashboardStats {
  userCount: number
  examCount: number
  activeExamCount: number
  questionCount: number
  averageScore: number
}

export interface QuestionAccuracy {
  questionId: number
  stem: string
  accuracyRate: number
  answerCount: number
}

export interface ExamStats {
  examId: number
  examName: string
  participantCount: number
  averageScore: number
  passRate: number
  questionAccuracy: QuestionAccuracy[]
}
