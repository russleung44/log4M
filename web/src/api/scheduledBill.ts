import http from '@/utils/http'
import type {
  ApiResponse,
  ScheduledBill,
  SaveScheduledBillDto,
  PageResult
} from '@/types'

export interface ScheduledBillQueryParams {
  current?: number
  size?: number
  keyword?: string
  enabled?: boolean
}

export class ScheduledBillApi {
  /**
   * 分页查询定时记账
   */
  static async pageQuery(params: ScheduledBillQueryParams) {
    const response = await http.get<ApiResponse<PageResult<ScheduledBill>>>('/scheduled-bills', { params })
    return response.data
  }

  /**
   * 根据ID获取定时记账
   */
  static async getById(id: number) {
    const response = await http.get<ApiResponse<ScheduledBill>>(`/scheduled-bills/${id}`)
    return response.data
  }

  /**
   * 创建定时记账
   */
  static async create(data: SaveScheduledBillDto) {
    const response = await http.post<ApiResponse<ScheduledBill>>('/scheduled-bills', data)
    return response.data
  }

  /**
   * 更新定时记账
   */
  static async update(id: number, data: SaveScheduledBillDto) {
    const response = await http.put<ApiResponse<boolean>>(`/scheduled-bills/${id}`, data)
    return response.data
  }

  /**
   * 删除定时记账
   */
  static async delete(id: number) {
    const response = await http.delete<ApiResponse<boolean>>(`/scheduled-bills/${id}`)
    return response.data
  }

  /**
   * 启用/禁用定时记账
   */
  static async toggle(id: number) {
    const response = await http.put<ApiResponse<boolean>>(`/scheduled-bills/${id}/toggle`)
    return response.data
  }

  /**
   * 立即执行一次
   */
  static async executeNow(id: number) {
    const response = await http.post<ApiResponse<unknown>>(`/scheduled-bills/${id}/execute`)
    return response.data
  }
}
