/**
 * Módulo da aplicação. Declarar o módulo faz o JavaFX ser carregado pelo module path,
 * o que permite executar o MainApp diretamente pela IDE.
 */
module com.barbermanager {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.logging;
    requires mysql.connector.j;

    // O JavaFX cria a aplicação e os controllers por reflexão
    exports com.barbermanager to javafx.graphics;
    opens com.barbermanager.controller to javafx.fxml;
    // PropertyValueFactory lê os getters das entidades nas tabelas
    opens com.barbermanager.model to javafx.base;
}
