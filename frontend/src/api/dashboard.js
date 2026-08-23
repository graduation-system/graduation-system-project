import request from './request'

export function getDashboardStats() {
  return request({ url: '/dashboard/stats', method: 'get' })
}

export function getRecentSelections(params) {
  return request({ url: '/dashboard/recent', method: 'get', params })
}

export function getTopicSelection() {
  return request({ url: '/dashboard/topic-selection', method: 'get' })
}

export function getTopicSelectionDetails() {
  return request({ url: '/dashboard/topic-selection/detail', method: 'get' })
}

export function getSelectionStatus() {
  return request({ url: '/dashboard/selection-status', method: 'get' })
}

export function getTopicType() {
  return request({ url: '/dashboard/topic-type', method: 'get' })
}

export function getDeptProgress() {
  return request({ url: '/dashboard/dept-progress', method: 'get' })
}

export function getStudentDashboard() {
  return request({ url: '/dashboard/student', method: 'get' })
}

export function getStudentTimeline(params) {
  return request({ url: '/dashboard/student/timeline', method: 'get', params })
}

export function getStudentReminders(params) {
  return request({ url: '/dashboard/student/reminders', method: 'get', params })
}

export function getStudentActivities(params) {
  return request({ url: '/dashboard/student/activities', method: 'get', params })
}
