const Session = {
    user: null,
    isAdmin() { return !!this.user && this.user.role === 'ADMIN'; },
};
