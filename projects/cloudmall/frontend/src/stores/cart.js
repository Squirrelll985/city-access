import { defineStore } from 'pinia'
import { cartApi } from '../api'

export const useCartStore = defineStore('cart', {
  state: () => ({ count: 0 }),
  actions: {
    async refresh() {
      try {
        this.count = await cartApi.count()
      } catch (e) {
        this.count = 0
      }
    }
  }
})
