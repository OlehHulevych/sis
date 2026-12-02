package cz.cvut.fel.ear.sis.security;

import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.model.User;
import jakarta.transaction.Transactional;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class SisUserDetailsService implements UserDetailsService {

    private final UserDao userDao;
    public SisUserDetailsService(UserDao userDao){
        this.userDao = userDao;
    }

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userDao.findByUsername(username);
        if(user == null) throw new UsernameNotFoundException("User " + username + " was not found");
        return new UserDetailsImpl(user);
    }
}
