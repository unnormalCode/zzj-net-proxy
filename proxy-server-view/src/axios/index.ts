import service from './service'

const request = (option) => {
  const { url, method, params, data, headers, responseType } = option

  return service.request({
    url: url,
    method,
    params,
    data: data,
    responseType: responseType,
    headers: {
      'Content-Type': 'application/json',
      ...headers
    }
  })
}

export default {
  get: <T = any>(option) => {
    return request({ method: 'get', ...option }) as Promise<T>
  },
  post: <T = any>(option) => {
    return request({ method: 'post', ...option }) as Promise<T>
  },
  delete: <T = any>(option) => {
    return request({ method: 'delete', ...option }) as Promise<T>
  },
  put: <T = any>(option) => {
    return request({ method: 'put', ...option }) as Promise<T>
  },
  cancelRequest: (url: string | string[]) => {
    return service.cancelRequest(url)
  },
  cancelAllRequest: () => {
    return service.cancelAllRequest()
  }
}
