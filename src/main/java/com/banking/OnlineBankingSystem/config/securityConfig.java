package com.banking.OnlineBankingSystem.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.banking.OnlineBankingSystem.service.MyUserDetailsService;

@Configuration // to tell spring this is a config class.
@EnableWebSecurity // to tell spring to follow this configuration.
public class securityConfig {

    @Autowired
    private MyUserDetailsService userDetailsService;

    @Autowired
    private JwtFilter jwtFilter;

    @Bean // to customize,you return a bean.
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // we return a new security filter chain object.
        // build() returns the object of security filter chaing by building it.

        // disable csrrf.
        http.csrf(customizer -> customizer.disable());
        // now to authorize it.
        http.authorizeHttpRequests(request -> request
                .requestMatchers("/customer/login",
                        "/customer/register",
                        "/actuator/health")
                .permitAll()
                .requestMatchers("/admin/**").hasAuthority("Admin")
                .anyRequest().authenticated());
        // now if you only write the above two lines.you will get ACCESS DENIED HTTP403
        // ERROR.
        // THIS IS BECAUSE YOU ARE TAKING username and password but you are not using
        // it.
        // for the browser,use formlogin.
        // http.formLogin(Customizer.withDefaults());
        // the below one is for postman.
        http.httpBasic(Customizer.withDefaults());
        // to make http stateless.now we don't deal with session id anymore.
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        // to add a jwt filter before username,password filter for token access.
        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
    /*
     * //WE ARE HARDCODING VALUES HERE FOR CHECKING IF SYSTEM IS WORKING.SO WE
     * COMMENT THIS CODE,SO THAT WE CAN WRITE FOR THE DATABASE.
     * 
     * @Bean
     * public UserDetailsService userDetailsService(){
     * //ONLY USING THE BELOW OBJECT WOULD GIVE UNAUTHORIZED ON POSTMAN,AS WE ARE
     * NOT USING DEFAULT SERVICE AND WE ARE USING OUR
     * //CUSTOMIZED SERVICE.
     * //TO PREVENT THIS.
     * //we use build() to build the object of UserDetails.
     * UserDetails user1=
     * User.withDefaultPasswordEncoder().username("kiran").password("k@123").roles(
     * "USER").build();
     * UserDetails user2=
     * User.withDefaultPasswordEncoder().username("harsh").password("h@123").roles(
     * "ADMIN").build();
     * 
     * return new InMemoryUserDetailsManager(user1,user2);//it is built in object
     * which implements
     * //user detailservice class of spring.
     * }
     */

    @Bean
    public AuthenticationProvider authenticationProvider() {
        // we will use a authenctication provider for databse.
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        // we use the below line to encrypt our usual passwords before checking them
        // with used passwords.
        provider.setPasswordEncoder(new BCryptPasswordEncoder(12));
        provider.setUserDetailsService(userDetailsService);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
