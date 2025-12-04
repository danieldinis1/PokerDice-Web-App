
import { Grid, Card, CardActionArea, CardContent, CardMedia, Typography, Button, Box } from "@mui/material";
import { Link } from 'react-router-dom';
import { useTheme } from '@mui/material/styles';
import useMediaQuery from '@mui/material/useMediaQuery';
import { useAuth } from "../../context/AuthContext";
import {useNavigate} from "react-router";

interface AuthorInfo {
    studentNumber: string;
    name: string;
    githubLink: string;
    email: string;
    image: string;
}

const authors: AuthorInfo[] = [
    {
        studentNumber: "50514",
        name: "Daniel Dinis",
        githubLink: "https://github.com/danieldinis1",
        email: "50514@alunos.isel.pt",
        image: "https://github.com/danieldinis1.png"
    },
    {
        studentNumber: "50542",
        name: "Rodrigo Meneses",
        githubLink: "https://github.com/rodrigobmeneses17",
        email: "50542@alunos.isel.pt",
        image: "https://github.com/rodrigobmeneses17.png"
    },
    {
        studentNumber: "50484",
        name: "Afonso Santos",
        githubLink: "https://github.com/AfonsoSantos44",
        email: "50484@alunos.isel.pt",
        image: "https://github.com/AfonsoSantos44.png"
    }
];

export default function AboutPage() {
    const theme = useTheme();
    const isMobile = useMediaQuery(theme.breakpoints.down('sm'));
    const navigate = useNavigate();

    const { token, logout } = useAuth();

    const handleLogout = async () => {
        await logout();
        navigate('/home');
    };

    return (
        <div className="aboutpage-wrapper">
            {/* Logout button in top right corner - only show when authenticated */}
            {token && (
                <button
                    className="logout-btn-corner"
                    onClick={handleLogout}
                >
                    Logout
                </button>
            )}

            <Box
                sx={{
                    minHeight: '100vh',
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    justifyContent: 'center',
                    backgroundColor: 'rgba(255, 255, 255, 0.7)',
                    padding: '40px 20px',
                }}
            >
                <Box
                    sx={{
                        maxWidth: '1000px',
                        width: '100%',
                        textAlign: 'center',
                    }}
                >
                    {/* About the Project Section */}
                    <Box sx={{ marginBottom: '4rem' }}>
                        <Typography variant="h3" gutterBottom sx={{ fontWeight: 'bold', color: '#1976d2' }}>
                            About the Project
                        </Typography>
                        <Card
                            sx={{
                                padding: '2rem',
                                backgroundColor: 'rgba(255, 255, 255, 0.9)',
                                boxShadow: 3,
                                borderRadius: '16px',
                                marginTop: '1.5rem'
                            }}
                        >
                            <Typography variant="h6" sx={{ lineHeight: 1.8, color: '#424242' }}>
                                This is a <strong>Spring + Kotlin</strong> / <strong>React + Vite + TypeScript</strong> project
                                that we developed at <strong>ISEL</strong> with professor <strong>Miguel Gamboa</strong> in
                                the subject of <strong>DAW (Desenvolvimento de Aplicações Web)</strong>.
                            </Typography>
                        </Card>
                    </Box>

                    {/* Developing Team Section */}
                    <Typography variant="h3" gutterBottom sx={{ fontWeight: 'bold', color: '#1976d2', marginBottom: '2rem' }}>
                        Developing Team
                    </Typography>

                    <Grid container spacing={3} justifyContent="center">
                        {authors.map((author, index) => (
                            <Grid item xs={10} sm={6} md={3} key={index}>
                                <Card raised={true} sx={{ '&:hover': { boxShadow: 6 }, maxWidth: 280 }}>
                                    <CardActionArea>
                                        <CardMedia
                                            component="img"
                                            sx={{
                                                height: isMobile ? '120px' : '150px',
                                                width: isMobile ? '120px' : '150px',
                                                margin: '20px auto',
                                                borderRadius: '50%'
                                            }}
                                            image={author.image}
                                            alt={author.name}
                                        />
                                        <CardContent>
                                            <Typography gutterBottom variant="h6" component="h2">
                                                {author.name}
                                            </Typography>
                                            <Typography variant="body2" color="textSecondary" component="p">
                                                {author.email}
                                            </Typography>
                                            <Box display="flex" justifyContent="center" marginTop={1}>
                                                <Button
                                                    size="small"
                                                    color="primary"
                                                    href={author.githubLink}
                                                    target="_blank"
                                                    rel="noopener noreferrer"
                                                >
                                                    GitHub
                                                </Button>
                                            </Box>
                                        </CardContent>
                                    </CardActionArea>
                                </Card>
                            </Grid>
                        ))}
                    </Grid>
                    <Box style={{ marginTop: '2rem', textAlign: 'center' }}>
                        <Link to="/" style={{ textDecoration: 'none' }}>
                            <Button variant="contained" color="primary">
                                Go to Home Page
                            </Button>
                        </Link>
                    </Box>
                </Box>
            </Box>
        </div>
    );
}