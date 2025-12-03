import {Paper} from "@mui/material";
import NotFound from "../../assets/daw404.png";
import * as React from "react";

export function NotFoundPage() {
    return (
        <Paper style={{
            height: '100vh',
            backgroundImage: `url(${NotFound})`,
            backgroundSize: '80%',
            backgroundPosition: 'center',
            overflow: 'hidden', // Hide overflow
        }}>
        </Paper>
    );
}