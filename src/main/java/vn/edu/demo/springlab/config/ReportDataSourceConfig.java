package vn.edu.demo.springlab.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class ReportDataSourceConfig {
    @Bean("reportDataSource")
    public DataSource reportDataSource(
            @Value("${app.report-datasource.url}") String url,
            @Value("${app.report-datasource.username}") String username,
            @Value("${app.report-datasource.password}") String password,
            @Value("${app.report-datasource.driver-class-name}") String driverClassName) {
        return DataSourceBuilder.create()
                .url(url)
                .username(username)
                .password(password)
                .driverClassName(driverClassName)
                .build();
    }

    @Bean("reportJdbcTemplate")
    public JdbcTemplate reportJdbcTemplate(@Qualifier("reportDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
