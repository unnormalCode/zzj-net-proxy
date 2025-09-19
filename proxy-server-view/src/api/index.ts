import request from '@/axios'

export const login = (params:object) => {
  return request.post({url: '/web/login', data: params})
}


export const clientList = (params:object) => {
  return request.post({url: '/web/clientList', data: params})
}

export const channelList = (params:object) => {
  return request.post({url: '/web/channelList', data: params})
}

export const disconnect = (params:object) => {
  return request.post({url: '/web/disconnect', data: params})
}
