import request from './request'

export function getMyAssignments(params) {
  return request({ url: '/assignment/my', method: 'get', params })
}

export function getAssignmentsByTeacher(teacherId) {
  return request({ url: `/assignment/teacher/${teacherId}`, method: 'get' })
}

export function getAssignmentsByStudent(studentId) {
  return request({ url: `/assignment/student/${studentId}`, method: 'get' })
}

export function getAssignmentPage(params) {
  return request({ url: '/assignment/page', method: 'get', params })
}

export function getTeacherCapacity(teacherId) {
  return request({ url: '/assignment/teacher-capacity', method: 'get', params: { teacherId } })
}

export function getStudentAssignmentPage(params) {
  return request({ url: '/assignment/student-page', method: 'get', params })
}

export function autoAssign() {
  return request({ url: '/assignment/auto-assign', method: 'post' })
}

export function manualAssign(data) {
  return request({ url: '/assignment/manual', method: 'post', params: data })
}

export function publicize() {
  return request({ url: '/assignment/publicize', method: 'post' })
}
