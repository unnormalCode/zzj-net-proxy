import {defineStore} from 'pinia';

let isLoggedIn:boolean
export const loginStore = defineStore('login', {
  state: () => ({
    isLoggedIn: false,
  }),

  getters: {
    getIsLoggedIn() {
      return this.isLoggedIn;
    }
  },

  actions: {
    setLogin() {
      this.isLoggedIn = true;
    },
    setLogout() {
      this.isLoggedIn = false;
    },
  },
});
