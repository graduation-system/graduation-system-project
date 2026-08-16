const TOPIC_TYPE_LABELS = Object.freeze({
  DESIGN: '工程设计',
  THEORY: '理论研究',
  APPLICATION: '应用开发',
  OTHER: '其他'
})

export function formatTopicType(topicType) {
  return TOPIC_TYPE_LABELS[topicType] || topicType || '-'
}
