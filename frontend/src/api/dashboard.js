import request from './request'

export function getDashboardStats(params) {
  return request({ url: '/dashboard/stats', method: 'get', params })
}

export function getDashboardGrades() {
  return request({ url: '/dashboard/grades', method: 'get' })
}

export function getRecentSelections(params) {
  return request({ url: '/dashboard/recent', method: 'get', params })
}

export function getTopicSelection(params) {
  return request({ url: '/dashboard/topic-selection', method: 'get', params })
}

export function getTopicSelectionDetails(params) {
  return request({ url: '/dashboard/topic-selection/detail', method: 'get', params })
}

export function getSelectionStatus(params) {
  return request({ url: '/dashboard/selection-status', method: 'get', params })
}

export function getTopicType(params) {
  return request({ url: '/dashboard/topic-type', method: 'get', params })
}

export function getDeptProgress(params) {
  return request({ url: '/dashboard/dept-progress', method: 'get', params })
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
