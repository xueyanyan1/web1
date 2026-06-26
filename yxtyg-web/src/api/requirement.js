import request from '@/utils/request'

export function importRequirements(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/requirement/import',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

export function getMyPendingList(params) {
  return request({
    url: '/requirement/my-pending-list',
    method: 'get',
    params
  })
}

export function submitFinalWorkload(data) {
  return request({
    url: '/requirement/submit-final-workload',
    method: 'post',
    data
  })
}

export function getRequirementList(params) {
  return request({
    url: '/requirement/list',
    method: 'get',
    params
  })
}

export function getRequirementDetail(id) {
  return request({
    url: `/requirement/detail/${id}`,
    method: 'get'
  })
}

export function addRequirement(data) {
  return request({
    url: '/requirement/add',
    method: 'post',
    data
  })
}

export function updateRequirement(data) {
  return request({
    url: '/requirement/update',
    method: 'post',
    data
  })
}

export function deleteRequirement(id) {
  return request({
    url: `/requirement/delete/${id}`,
    method: 'post'
  })
}
